// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeShelvesTest {
    @Test
    fun greetingFollowsLocalHour() {
        assertEquals(0, localHour(0L, 0))
        assertEquals(3, localHour(0L, 210))
        assertEquals(23, localHour(0L, -60))
        assertEquals(Greeting.Night, greetingFor(4))
        assertEquals(Greeting.Morning, greetingFor(5))
        assertEquals(Greeting.Morning, greetingFor(11))
        assertEquals(Greeting.Afternoon, greetingFor(12))
        assertEquals(Greeting.Afternoon, greetingFor(16))
        assertEquals(Greeting.Evening, greetingFor(17))
        assertEquals(Greeting.Evening, greetingFor(21))
        assertEquals(Greeting.Night, greetingFor(22))
        assertEquals(Greeting.Night, greetingFor(0))
        assertEquals(Greeting.Night, buildHome(HomeInput(emptyList(), emptyList(), emptyList(), emptyList(), 0L), 3).greeting)
    }

    @Test
    fun pinnedFoldersAreFirstAndOmittedWhenEmpty() {
        val track = track(id = "t")
        val bare = buildHome(input(listOf(track)), 10)
        assertTrue(bare.shelves.none { it.kind == HomeShelfKind.PinnedFolders })
        val pins = listOf(
            PinnedFolder("Music/موسیقی", PinnedFolderKind.Local, "موسیقی", 0, 1, listOf(4L)),
            PinnedFolder("chat:7", PinnedFolderKind.TelegramGroup, "Channel", 1, 2),
        )
        val model = buildHome(input(listOf(track)).copy(pinned = pins), 10)
        assertEquals(HomeShelfKind.PinnedFolders, model.shelves.first().kind)
        val cards = model.shelves.first().items.filterIsInstance<HomeItem.Folder>()
        assertEquals(listOf("Music/موسیقی", "chat:7"), cards.map { it.folderKey })
        assertEquals(listOf("موسیقی", "Channel"), cards.map { it.title })
        assertEquals("Music", cards[0].parentPath)
        assertEquals(PinnedFolderKind.TelegramGroup, cards[1].kind)
        val played = buildHome(input(listOf(track(id = "t", played = 5L))).copy(pinned = pins), 10)
        assertEquals(
            listOf(HomeShelfKind.ContinueListening, HomeShelfKind.PinnedFolders),
            played.shelves.take(2).map { it.kind },
        )
        val onlyPins = buildHome(
            HomeInput(emptyList(), emptyList(), emptyList(), emptyList(), 0L, pins),
            10,
        )
        assertTrue(onlyPins.shelves.isEmpty())
    }

    @Test
    fun emptyLibraryHidesEveryShelf() {
        val model = buildHome(input(emptyList()), 10)
        assertTrue(model.shelves.isEmpty())
        assertNull(model.accentAlbumId)
    }

    @Test
    fun ordersLimitsAndHidesEmptyShelves() {
        val tracks = (1..13).map { index ->
            track(
                id = "t$index",
                played = 1_000L - index,
                count = index,
                added = index.toLong(),
                album = "alb-$index",
            )
        } + track(id = "heart", favorite = 50L, added = 1L) + track(id = "fresh", added = 90L)
        val albums = (1..8).map { HomeAlbum("alb-$it", "Album $it", "Ada", it.toLong()) }
        val model = buildHome(
            input(tracks, albums = albums, now = 2_000L),
            hour = 10,
        )
        assertEquals(
            listOf(
                HomeShelfKind.ContinueListening,
                HomeShelfKind.RecentlyPlayed,
                HomeShelfKind.RecentlyAdded,
                HomeShelfKind.MostPlayed,
                HomeShelfKind.Mixes,
            ),
            model.shelves.map { it.kind },
        )
        assertTrue(model.shelves.all { it.items.isNotEmpty() })
        assertTrue(model.shelves.none { it.kind == HomeShelfKind.NewFromTelegram })
        val recent = shelf(model, HomeShelfKind.RecentlyPlayed)
        assertEquals(HOME_SHELF_LIMIT, recent.items.size)
        assertEquals("t1", (recent.items.first() as HomeItem.Track).copyId)
        val tied = buildHome(
            input(
                listOf(
                    track(id = "b", played = 10L),
                    track(id = "a", played = 10L),
                ),
                now = 20L,
            ),
            10,
        )
        val tiedRecent = shelf(tied, HomeShelfKind.RecentlyPlayed).items.map { (it as HomeItem.Track).copyId }
        assertEquals(listOf("a", "b"), tiedRecent)
        assertEquals(1L, model.accentAlbumId)
    }

    @Test
    fun newFromTelegramIgnoresANormalMusicFolder() {
        val model = buildHome(
            input(
                listOf(
                    track(id = "amir", added = 5L, folder = "Music/Amir Tataloo"),
                    track(id = "tg", added = 9L, telegram = true, folder = "Telegram/Music"),
                ),
            ),
            10,
        )
        assertEquals(listOf("tg"), ids(shelf(model, HomeShelfKind.NewFromTelegram)))
        assertEquals(listOf("amir"), ids(shelf(model, HomeShelfKind.RecentlyAdded)))
    }

    @Test
    fun mostPlayedUsesTheLastThirtyDaysThenAllTime() {
        val now = 100L * 24 * 60 * 60 * 1000
        val old = now - HOME_MOST_PLAYED_WINDOW_MS - 1
        val recent = now - 1_000
        val windowed = buildHome(
            input(
                tracks = listOf(
                    track(id = "veteran", count = 9, played = old),
                    track(id = "now", count = 1, played = recent),
                ),
                plays = listOf(HomePlay("veteran", old), HomePlay("now", recent)),
                now = now,
            ),
            12,
        )
        assertEquals(listOf("now"), ids(shelf(windowed, HomeShelfKind.MostPlayed)))
        val allTime = buildHome(
            input(
                tracks = listOf(
                    track(id = "veteran", count = 9, played = old),
                    track(id = "other", count = 2, played = old),
                ),
                plays = listOf(HomePlay("veteran", old), HomePlay("other", old)),
                now = now,
            ),
            12,
        )
        assertEquals(listOf("veteran", "other"), ids(shelf(allTime, HomeShelfKind.MostPlayed)))
    }

    @Test
    fun mixesAreDeterministicAndUseAlbumOrGenre() {
        val adaLow = track(id = "a-low", artist = "Ada", artistId = "ada", album = "shared", count = 1, played = 5L, genre = "Rock")
        val adaHigh = track(id = "a-high", artist = "Ada", artistId = "ada", album = "shared", count = 4, played = 6L, genre = "Rock")
        val sameAlbum = track(id = "guest", artist = "Bea", artistId = "bea", album = "shared", count = 3, played = 1L)
        val sameGenre = track(id = "rock", artist = "Cy", artistId = "cy", album = "other", count = 2, genre = " rock ")
        val jazz = track(id = "jazz", artist = "Dee", artistId = "dee", album = "far", genre = "Jazz", count = 8, played = 9L)
        val base = listOf(jazz, sameGenre, sameAlbum, adaLow, adaHigh)
        val forward = buildHome(input(base, now = 20L, plays = listOf(HomePlay("a-high", 6L), HomePlay("jazz", 9L))), 15)
        val backward = buildHome(input(base.reversed(), now = 20L, plays = listOf(HomePlay("jazz", 9L), HomePlay("a-high", 6L))), 15)
        val mixes = shelf(forward, HomeShelfKind.Mixes).items.filterIsInstance<HomeItem.Mix>()
        assertEquals(mixes, shelf(backward, HomeShelfKind.Mixes).items)
        assertEquals("Dee", mixes.first().artistName)
        val ada = mixes.first { it.artistName == "Ada" }
        assertEquals(listOf("a-high", "a-low", "guest", "rock"), ada.copyIds)
        assertTrue("jazz" !in ada.copyIds)
        val many = (1..30).map { track(id = "m$it", artist = "Ada", artistId = "ada", count = it, played = 1L) }
        val capped = buildHome(input(many, now = 5L, plays = listOf(HomePlay("ada", 1L))), 10)
        val mix = shelf(capped, HomeShelfKind.Mixes).items.filterIsInstance<HomeItem.Mix>().single()
        assertEquals(HOME_MIX_TRACKS, mix.copyIds.size)
        val artists = (1..5).map { index ->
            track(id = "p$index", artist = "A$index", artistId = "id$index", count = index, played = index.toLong())
        }
        val top = buildHome(
            input(artists, now = 10L, plays = artists.map { HomePlay(it.clusterKey, 1L) }),
            10,
        )
        assertEquals(HOME_MIX_LIMIT, shelf(top, HomeShelfKind.Mixes).items.size)
    }

    @Test
    fun continueListeningUsesTheNewestListThenTheTrack() {
        val albumTracks = listOf(
            track(id = "a1", album = "alb", played = 10L),
            track(id = "a2", album = "alb", played = 40L),
        )
        val albums = listOf(HomeAlbum("alb", "Night", "Ada", 3L))
        val fromAlbum = buildHome(input(albumTracks, albums = albums, now = 50L), 8)
        val resume = shelf(fromAlbum, HomeShelfKind.ContinueListening).items.single() as HomeItem.Resume
        assertEquals("Night", resume.title)
        assertEquals("a2", resume.copyIds[resume.startIndex])
        val single = buildHome(
            input(
                listOf(track(id = "solo", played = 3L).copy(mediaStoreId = 9L, mediaStoreAlbumId = 4L)),
                now = 10L,
            ),
            8,
        )
        val trackResume = shelf(single, HomeShelfKind.ContinueListening).items.single() as HomeItem.Resume
        assertEquals(listOf("solo"), trackResume.copyIds)
        assertEquals(9L, trackResume.mediaStoreId)
        assertEquals(4L, trackResume.mediaStoreAlbumId)
        val never = buildHome(input(listOf(track(id = "quiet")), now = 10L), 8)
        assertTrue(never.shelves.none { it.kind == HomeShelfKind.ContinueListening })
        val missingArt = buildHome(
            input(listOf(track(id = "solo", played = 3L).copy(mediaStoreId = 0L, mediaStoreAlbumId = 0L)), now = 10L),
            8,
        )
        val blankArt = shelf(missingArt, HomeShelfKind.ContinueListening).items.single() as HomeItem.Resume
        assertNull(blankArt.mediaStoreId)
        assertNull(blankArt.mediaStoreAlbumId)
        val staleNow = HOME_MOST_PLAYED_WINDOW_MS + 5_000L
        val stale = buildHome(
            input(
                listOf(
                    track(id = "old", played = 1L),
                    track(id = "new", played = staleNow - 1_000L, added = 2L),
                ),
                now = staleNow,
            ),
            8,
        )
        assertEquals(listOf("old"), ids(shelf(stale, HomeShelfKind.NotHeard)))
    }

    @Test
    fun shelvesKeepOneCopyAndSumPlayCounts() {
        val tracks = listOf(
            track(id = "a", cluster = "c", preferred = true, count = 2, played = 10L),
            track(id = "b", cluster = "c", preferred = false, count = 3, played = 50L),
            track(id = "solo", cluster = "d", count = 4, played = 40L),
        )
        val model = buildHome(input(tracks, now = 100L), 10)
        assertEquals(listOf("solo", "a"), ids(shelf(model, HomeShelfKind.RecentlyPlayed)))
        assertEquals(listOf("a", "solo"), ids(shelf(model, HomeShelfKind.MostPlayed)))
    }
}

private fun shelf(model: HomeModel, kind: HomeShelfKind): HomeShelf = model.shelves.first { it.kind == kind }

private fun ids(shelf: HomeShelf): List<String> = shelf.items.map { (it as HomeItem.Track).copyId }

private fun input(
    tracks: List<HomeTrack>,
    albums: List<HomeAlbum> = emptyList(),
    playlists: List<HomePlaylistInput> = emptyList(),
    plays: List<HomePlay> = emptyList(),
    now: Long = 1_000L,
) = HomeInput(tracks, albums, playlists, plays, now)

private fun track(
    id: String,
    artist: String = "Ada",
    artistId: String? = null,
    album: String? = null,
    played: Long? = null,
    count: Int = if (played == null) 0 else 1,
    added: Long = 1L,
    favorite: Long? = null,
    genre: String? = null,
    art: Long? = album?.removePrefix("alb-")?.toLongOrNull(),
    cluster: String? = null,
    telegram: Boolean = false,
    folder: String = "",
    preferred: Boolean = true,
) = HomeTrack(
    copyId = id,
    clusterKey = cluster ?: id,
    title = id,
    artistName = artist,
    artistId = artistId,
    albumId = album,
    albumTitle = album,
    genre = genre,
    addedAtMs = added,
    playCount = count,
    lastPlayedAtMs = played,
    favoritedAtMs = favorite,
    mediaStoreAlbumId = art,
    telegram = telegram,
    folder = folder,
    preferred = preferred,
)

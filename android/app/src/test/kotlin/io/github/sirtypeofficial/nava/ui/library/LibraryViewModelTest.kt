// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import io.github.sirtypeofficial.nava.library.ClusterPlayStat
import io.github.sirtypeofficial.nava.ui.playlist.SmartList
import io.github.sirtypeofficial.nava.ui.playlist.smartPageCount
import io.github.sirtypeofficial.nava.local.SyncReason
import io.github.sirtypeofficial.nava.local.SyncReport
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.FakePermissions
import io.github.sirtypeofficial.nava.ui.FakePlayerController
import io.github.sirtypeofficial.nava.ui.FakeScanner
import io.github.sirtypeofficial.nava.ui.FakeSettings
import io.github.sirtypeofficial.nava.ui.runVmTest
import io.github.sirtypeofficial.nava.player.NextUpRule
import io.github.sirtypeofficial.nava.settings.FolderSort
import io.github.sirtypeofficial.nava.settings.LibraryScanFilter
import io.github.sirtypeofficial.nava.settings.SongSort
import io.github.sirtypeofficial.nava.settings.SongSortField
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.AlbumId
import io.github.sirtypeofficial.nava.model.Artist
import io.github.sirtypeofficial.nava.model.ArtistId
import io.github.sirtypeofficial.nava.model.ClusterId
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.ui.sampleRow
import kotlinx.coroutines.flow.flowOf
import androidx.paging.testing.asSnapshot
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryViewModelTest {
    @Test
    fun `shows songs and plays the tapped index`() = runVmTest {
        val songs = MutableStateFlow(listOf(sampleRow("ms:1", "One"), sampleRow("ms:2", "Two")))
        val player = FakePlayerController()
        val scanner = FakeScanner()
        val viewModel = LibraryViewModel(FakeLibraryRepository(songs), player, FakePermissions(true), scanner, FakeSettings())
        advanceUntilIdle()
        assertEquals(listOf("One", "Two"), viewModel.songs.asSnapshot().map { it.copy.title })
        assertEquals(listOf(SyncReason.ColdStart), scanner.reasons)
        viewModel.play("ms:2")
        advanceUntilIdle()
        val request = player.plays.single()
        assertEquals(1, request.startIndex)
        assertEquals(listOf(CopyId("ms:1"), CopyId("ms:2")), request.copyIds)
        assertEquals(false, request.shuffle)
    }

    @Test
    fun `scans after audio permission is granted`() = runVmTest {
        val scanner = FakeScanner()
        val permissions = FakePermissions(false)
        val viewModel = LibraryViewModel(
            FakeLibraryRepository(),
            FakePlayerController(),
            permissions,
            scanner,
            FakeSettings(),
        )
        advanceUntilIdle()
        assertEquals(AccessState.NeedsPermission, viewModel.state.value.access)
        assertTrue(scanner.reasons.isEmpty())
        permissions.granted = true
        viewModel.onPermissionResult(true)
        advanceUntilIdle()
        assertEquals(AccessState.Ready, viewModel.state.value.access)
        assertEquals(listOf(SyncReason.AfterPermission), scanner.reasons)
        viewModel.onPermissionResult(true)
        advanceUntilIdle()
        assertEquals(1, scanner.reasons.size)
    }

    @Test
    fun `hide duplicates keeps preferred songs`() = runVmTest {
        val songs = MutableStateFlow(
            listOf(
                sampleRow("a", "A").copy(isPreferred = true),
                sampleRow("b", "B").copy(isPreferred = false),
            ),
        )
        val settings = FakeSettings(false)
        val player = FakePlayerController()
        val viewModel = LibraryViewModel(
            FakeLibraryRepository(songs),
            player,
            FakePermissions(true),
            FakeScanner(),
            settings,
        )
        advanceUntilIdle()
        assertEquals(listOf("A", "B"), viewModel.songs.asSnapshot().map { it.copy.title })
        settings.setHideDuplicates(true)
        advanceUntilIdle()
        assertEquals(listOf("A"), viewModel.songs.asSnapshot().map { it.copy.title })
        viewModel.playAll(shuffle = false)
        advanceUntilIdle()
        assertEquals(listOf(CopyId("a")), player.plays.single().copyIds)
    }

    @Test
    fun `sorts by file name and queues the same album`() = runVmTest {
        val ten = sampleRow("ms:10", "Ten").copy(locatorSummary = "Music/track10.mp3")
        val two = sampleRow("ms:2", "Two").copy(locatorSummary = "Music/track2.mp3")
        val songs = MutableStateFlow(listOf(ten, two))
        val settings = FakeSettings()
        val player = FakePlayerController()
        val viewModel = LibraryViewModel(FakeLibraryRepository(songs), player, FakePermissions(true), FakeScanner(), settings)
        advanceUntilIdle()
        settings.setSongSort(SongSort(SongSortField.FileName, descending = false))
        advanceUntilIdle()
        assertEquals(listOf("Two", "Ten"), viewModel.songs.asSnapshot().map { it.copy.title })
        val albumA = sampleRow("ms:a", "A").let { row -> row.copy(copy = row.copy.copy(album = "Same")) }
        val albumB = sampleRow("ms:b", "B").let { row -> row.copy(copy = row.copy.copy(album = "Other")) }
        songs.value = listOf(albumB, albumA)
        settings.setNextUpRule(NextUpRule.SameAlbum.storageKey())
        advanceUntilIdle()
        viewModel.play("ms:a")
        advanceUntilIdle()
        assertEquals(listOf(CopyId("ms:a")), player.plays.single().copyIds)
        viewModel.playNext("ms:a")
        viewModel.addToQueue("ms:a")
        advanceUntilIdle()
        assertEquals(CopyId("ms:a"), player.playedNext.single())
        assertEquals(CopyId("ms:a"), player.queued.single())
    }

    @Test
    fun `play all and shuffle use every matching id`() = runVmTest {
        val songs = MutableStateFlow(listOf(sampleRow("a", "A"), sampleRow("b", "B"), sampleRow("c", "C")))
        val player = FakePlayerController()
        val viewModel = LibraryViewModel(FakeLibraryRepository(songs), player, FakePermissions(true), FakeScanner(), FakeSettings())
        advanceUntilIdle()
        viewModel.playAll(shuffle = false)
        advanceUntilIdle()
        assertEquals(listOf(CopyId("a"), CopyId("b"), CopyId("c")), player.plays.single().copyIds)
        assertFalse(player.plays.single().shuffle)
        viewModel.playAll(shuffle = true)
        advanceUntilIdle()
        assertEquals(3, player.plays.last().copyIds.size)
        assertTrue(player.plays.last().shuffle)
    }

    @Test
    fun `a failed scan shows an error and retry scans again`() = runVmTest {
        val scanner = FakeScanner()
        scanner.failure = IllegalStateException("provider")
        val viewModel = LibraryViewModel(
            FakeLibraryRepository(),
            FakePlayerController(),
            FakePermissions(true),
            scanner,
            FakeSettings(),
        )
        advanceUntilIdle()
        assertTrue(viewModel.state.value.scanFailed)
        scanner.failure = null
        viewModel.retryScan()
        advanceUntilIdle()
        assertFalse(viewModel.state.value.scanFailed)
        assertEquals(listOf(SyncReason.ColdStart, SyncReason.UserRefresh), scanner.reasons)
    }

    @Test
    fun `rescan asks for a full refresh and reports how many songs were kept`() = runVmTest {
        val scanner = FakeScanner()
        scanner.report = SyncReport(upserted = 4, removed = 0, failed = 0, kept = 3)
        val viewModel = LibraryViewModel(
            FakeLibraryRepository(),
            FakePlayerController(),
            FakePermissions(true),
            scanner,
            FakeSettings(),
        )
        val found = mutableListOf<Int>()
        val collector = launch { viewModel.foundSongs.collect { found += it } }
        advanceUntilIdle()
        viewModel.rescan()
        advanceUntilIdle()
        assertEquals(listOf(SyncReason.ColdStart, SyncReason.UserRefresh), scanner.reasons)
        assertEquals(listOf(3), found)
        collector.cancel()
    }

    @Test
    fun `folders tab applies music-folder rules and persists sort`() = runVmTest {
        val older = sampleRow("a", "Older", folder = "Music/A").let { row ->
            row.copy(copy = row.copy.copy(addedAtEpochMs = 1), locatorSummary = "Music/A/a.mp3")
        }
        val newer = sampleRow("b", "Newer", folder = "Music/B").let { row ->
            row.copy(copy = row.copy.copy(addedAtEpochMs = 20), locatorSummary = "Music/B/b.mp3")
        }
        val hidden = sampleRow("p", "Pod", folder = "Podcasts")
        val settings = FakeSettings()
        val viewModel = LibraryViewModel(
            FakeLibraryRepository(MutableStateFlow(listOf(older, newer, hidden))),
            FakePlayerController(),
            FakePermissions(true),
            FakeScanner(),
            settings,
        )
        advanceUntilIdle()
        assertEquals(listOf("Music/A", "Music/B", "Podcasts"), viewModel.folders.asSnapshot().map { it.path })
        settings.setLibraryScan(LibraryScanFilter(excludeFolders = setOf("Podcasts")))
        advanceUntilIdle()
        assertEquals(listOf("A", "B"), viewModel.folders.asSnapshot().map { it.name })
        viewModel.setFolderSort(FolderSort.RecentlyAdded)
        advanceUntilIdle()
        assertEquals(FolderSort.RecentlyAdded, viewModel.state.value.folderSort)
        assertEquals(listOf("B", "A"), viewModel.folders.asSnapshot().map { it.name })
    }

    @Test
    fun `folder song sort is persisted and orders path then file name`() = runVmTest {
        val ten = sampleRow("10", "Ten", folder = "Music/A").copy(locatorSummary = "Music/A/track10.mp3")
        val two = sampleRow("2", "Two", folder = "Music/A").copy(locatorSummary = "Music/A/track2.mp3")
        val settings = FakeSettings()
        val viewModel = LibraryViewModel(
            FakeLibraryRepository(MutableStateFlow(listOf(ten, two))),
            FakePlayerController(),
            FakePermissions(true),
            FakeScanner(),
            settings,
        )
        advanceUntilIdle()
        val sort = SongSort(SongSortField.Folder, descending = false)
        viewModel.setSongSort(sort)
        advanceUntilIdle()
        assertEquals(sort, viewModel.state.value.songSort)
        assertEquals(listOf("Two", "Ten"), viewModel.songs.asSnapshot().map { it.copy.title })
    }

    @Test
    fun `folder aggregation runs on the injected dispatcher`() = runVmTest {
        val seen = mutableListOf<String>()
        val io = object : CoroutineDispatcher() {
            override fun isDispatchNeeded(context: CoroutineContext): Boolean = true

            override fun dispatch(context: CoroutineContext, block: Runnable) {
                seen += "aggregate"
                block.run()
            }
        }
        val viewModel = LibraryViewModel(
            FakeLibraryRepository(MutableStateFlow(listOf(sampleRow("a", "A", folder = "Music/A")))),
            FakePlayerController(),
            FakePermissions(true),
            FakeScanner(),
            FakeSettings(),
            folderContext = io,
        )
        advanceUntilIdle()
        assertEquals(listOf("Music/A"), viewModel.folders.asSnapshot().map { it.path })
        assertTrue(seen.isNotEmpty())
    }

    @Test
    fun `icon list counts follow the library and play stats`() = runVmTest {
        val plain = sampleRow("copy-a", "Alpha", folder = "Music/A")
        val tied = sampleRow("copy-b", "Beta", folder = "Music/A").let { row ->
            row.copy(copy = row.copy.copy(clusterId = ClusterId("cluster-b")))
        }
        val quiet = sampleRow("copy-c", "Zebra", folder = "Music/B")
        val telegram = sampleRow("copy-t", "Wire", folder = "Music/C").let { row ->
            row.copy(copy = row.copy.copy(source = SourceKind.Telegram, clusterId = ClusterId("cluster-t")))
        }
        val smart = CountingSmartLists(favorites = 2, recentlyPlayed = 3)
        val viewModel = LibraryViewModel(
            FakeLibraryRepository(
                MutableStateFlow(listOf(quiet, tied, telegram, plain)),
                albumsFlow = flowOf(listOf(Album(AlbumId("album:1"), "Night", null, null, null, 1))),
                artistsFlow = flowOf(listOf(Artist(ArtistId("artist:1"), "Person", 1, 1))),
            ),
            FakePlayerController(),
            FakePermissions(true),
            FakeScanner(),
            FakeSettings(),
            favoriteKeys = MutableStateFlow(setOf("copy-a", "cluster-t")),
            playlistCounts = MutableStateFlow(3),
            clusterStats = MutableStateFlow(
                mapOf(
                    "copy-a" to ClusterPlayStat(4, 30L),
                    "cluster-b" to ClusterPlayStat(4, 10L),
                    "cluster-t" to ClusterPlayStat(1, 20L),
                ),
            ),
            smartLists = smart,
        )
        advanceUntilIdle()
        val home = viewModel.state.value.home
        assertEquals(smartPageCount(smart.rows(SmartList.Favorites)), home.liked)
        assertEquals(smartPageCount(smart.rows(SmartList.RecentlyPlayed)), home.recentlyPlayed)
        assertEquals(2, home.liked)
        assertEquals(3, home.playlists)
        assertEquals(1, home.artists)
        assertEquals(1, home.albums)
        assertEquals(4, home.songs)
        assertEquals(3, home.folders)
        assertEquals(1, home.telegram)
        assertEquals(3, home.recentlyPlayed)
        viewModel.setSongSort(SongSort(SongSortField.PlayCount, descending = true))
        advanceUntilIdle()
        assertEquals(
            listOf("Alpha", "Beta", "Wire", "Zebra"),
            viewModel.songs.asSnapshot().map { it.copy.title },
        )
        viewModel.setSongSort(SongSort(SongSortField.LastPlayed, descending = false))
        advanceUntilIdle()
        assertEquals(
            listOf("Beta", "Wire", "Alpha", "Zebra"),
            viewModel.songs.asSnapshot().map { it.copy.title },
        )
    }
}

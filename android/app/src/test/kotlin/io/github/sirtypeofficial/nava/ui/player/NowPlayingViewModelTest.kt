// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.FavoriteSource
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.model.SourceKind
import io.github.sirtypeofficial.nava.player.PlayerState
import io.github.sirtypeofficial.nava.player.QueueEntry
import io.github.sirtypeofficial.nava.player.QueueOrigin
import io.github.sirtypeofficial.nava.player.RepeatMode
import io.github.sirtypeofficial.nava.player.SleepTimer
import io.github.sirtypeofficial.nava.player.SleepTimerMode
import io.github.sirtypeofficial.nava.settings.LrcLibOutcome
import io.github.sirtypeofficial.nava.settings.LrcLibQuery
import io.github.sirtypeofficial.nava.settings.LyricsResultStore
import io.github.sirtypeofficial.nava.settings.LyricsSource
import io.github.sirtypeofficial.nava.settings.SleepTimerPreference
import io.github.sirtypeofficial.nava.settings.StoredLyrics
import io.github.sirtypeofficial.nava.settings.StoredLyricsKind
import io.github.sirtypeofficial.nava.settings.TrackLyricsReader
import io.github.sirtypeofficial.nava.settings.lyricsCacheKey
import io.github.sirtypeofficial.nava.settings.currentLineIndex
import io.github.sirtypeofficial.nava.ui.FakeFavoritesRepository
import io.github.sirtypeofficial.nava.ui.FakeLibraryRepository
import io.github.sirtypeofficial.nava.ui.FakePlayerController
import io.github.sirtypeofficial.nava.ui.FakeSettings
import io.github.sirtypeofficial.nava.ui.runVmTest
import io.github.sirtypeofficial.nava.ui.sampleRow
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NowPlayingViewModelTest {
    @Test
    fun `maps the current song and queue actions`() = runVmTest {
        val repository = FakeLibraryRepository(
            MutableStateFlow(
                listOf(
                    sampleRow("ms:external:1", "Dawn", "Mira").copy(
                        albumLibraryId = "album:1",
                        artistLibraryId = "artist:1",
                        mediaStoreId = 9L,
                    ),
                ),
            ),
        )
        val player = FakePlayerController()
        val viewModel = NowPlayingViewModel(repository, player, clock = { 5_000 })
        player.emit(
            PlayerState(
                queue = listOf(
                    QueueEntry("e1", CopyId("ms:external:1"), QueueOrigin.Context),
                    QueueEntry("e2", CopyId("ms:external:2"), QueueOrigin.UserQueue),
                ),
                currentIndex = 0,
                isPlaying = true,
                positionMs = 4_000,
                durationMs = 180_000,
                shuffle = false,
                repeat = RepeatMode.Off,
                speed = 1f,
                error = null,
            ),
        )
        advanceUntilIdle()
        val state = viewModel.state.value
        assertEquals("Dawn", state.title)
        assertEquals("Mira", state.artist)
        assertEquals("ms:external:1", state.copyId)
        assertEquals("album:1", state.albumLibraryId)
        assertEquals("artist:1", state.artistLibraryId)
        assertEquals(9L, state.mediaStoreId)
        assertTrue(canShareLocalFile(state.source, state.mediaStoreId, state.documentUri))
        assertTrue(state.isPlaying)
        assertTrue(state.hasTrack)
        assertEquals(4_000, state.positionMs)
        assertEquals(5_000, state.sampledAtMs)
        assertTrue(state.queue[1].userQueued)
        viewModel.previous()
        viewModel.setShuffle(true)
        viewModel.jumpTo(1)
        viewModel.move(1, 0)
        viewModel.playNextAt(1)
        viewModel.addToQueueAt(1)
        viewModel.playNextAt(9)
        advanceUntilIdle()
        assertEquals(1, player.previousCalls)
        assertEquals(true, player.shuffle)
        assertEquals(1, player.jumped)
        assertEquals(1 to 0, player.moved)
        assertEquals(listOf(CopyId("ms:external:2")), player.playedNext)
        assertEquals(listOf(CopyId("ms:external:2")), player.queued)
    }

    @Test
    fun `heart toggles the playing copy`() = runVmTest {
        val favorites = FakeFavoritesRepository()
        val player = FakePlayerController()
        val viewModel = NowPlayingViewModel(
            repository = FakeLibraryRepository(MutableStateFlow(listOf(sampleRow("ms:1", "Dawn")))),
            player = player,
            favorites = favorites,
            clock = { 1 },
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )
        try {
            player.emit(
                PlayerState(
                    queue = listOf(QueueEntry("e1", CopyId("ms:1"), QueueOrigin.Context)),
                    currentIndex = 0,
                    isPlaying = true,
                    positionMs = 0,
                    durationMs = 1_000,
                    shuffle = false,
                    repeat = RepeatMode.Off,
                    speed = 1f,
                    error = null,
                ),
            )
            advanceUntilIdle()
            assertFalse(viewModel.state.value.favorite)
            viewModel.toggleFavorite()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.favorite)
            assertEquals("ms:1" to FavoriteSource.Local, favorites.toggles.single())
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `position advances while playing and holds while paused`() {
        assertEquals(6_500, displayedPositionMs(4_000, true, 180_000, 1_000, 3_500))
        assertEquals(4_000, displayedPositionMs(4_000, false, 180_000, 1_000, 9_000))
        assertEquals(180_000, displayedPositionMs(179_000, true, 180_000, 0, 5_000))
    }

    @Test
    fun `sleep timer starts extends and cancels`() = runVmTest {
        val sleep = SleepTimer(clock = { 1_000L })
        val settings = FakeSettings()
        val viewModel = NowPlayingViewModel(
            repository = FakeLibraryRepository(),
            player = FakePlayerController(),
            sleep = sleep,
            settings = settings,
            clock = { 1_000L },
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )
        try {
            advanceUntilIdle()
            assertEquals(30, viewModel.state.value.sleepPreference.minutes)
            assertEquals(SleepTimerMode.Off, viewModel.state.value.sleepMode)
            viewModel.startSleepMinutes(0)
            assertEquals(SleepTimerMode.Off, sleep.state.value.mode)
            viewModel.setSleepFade(true)
            viewModel.startSleepMinutes(15)
            advanceUntilIdle()
            assertEquals(SleepTimerMode.Timed, viewModel.state.value.sleepMode)
            assertEquals(1_000L + 15 * 60_000L, viewModel.state.value.sleepDeadlineEpochMs)
            assertTrue(viewModel.state.value.sleepFade)
            assertEquals(SleepTimerPreference(minutes = 15, fade = true), settings.savedSleep.value)
            viewModel.extendSleep()
            advanceUntilIdle()
            assertEquals(1_000L + 20 * 60_000L, viewModel.state.value.sleepDeadlineEpochMs)
            viewModel.cancelSleep()
            advanceUntilIdle()
            assertEquals(SleepTimerMode.Off, viewModel.state.value.sleepMode)
            viewModel.startSleepEndOfTrack()
            advanceUntilIdle()
            assertEquals(SleepTimerMode.EndOfTrack, viewModel.state.value.sleepMode)
            assertEquals(true, settings.savedSleep.value.endOfTrack)
            assertEquals(true, settings.savedSleep.value.fade)
            assertEquals(15, settings.savedSleep.value.minutes)
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `lyrics load for the playing track and stay cached`() = runVmTest {
        var reads = 0
        val reader = TrackLyricsReader { _, copyId, _ ->
            reads += 1
            if (copyId.endsWith(":2")) "[00:02.00]Second" else "[00:01.00]Hello\n[00:02.00]There"
        }
        val player = FakePlayerController()
        val viewModel = lyricsModel(
            rows = listOf(
                lyricRow("ms:external:1", "/Music/Dawn.mp3"),
                lyricRow("ms:external:2", "/Music/Dusk.mp3"),
            ),
            player = player,
            reader = reader,
            scheduler = testScheduler,
        )
        try {
            player.emit(queued(0))
            advanceUntilIdle()
            viewModel.showLyrics()
            advanceUntilIdle()
            val ready = viewModel.lyrics.value
            assertEquals(LyricsPhase.Ready, ready.phase)
            assertTrue(ready.synced)
            assertEquals(listOf("Hello", "There"), ready.lines.map { it.text })
            assertEquals(0, currentLineIndex(ready.lines, 1_500))
            assertEquals(1, currentLineIndex(ready.lines, 2_000))
            viewModel.hideLyrics()
            assertEquals(LyricsPhase.Closed, viewModel.lyrics.value.phase)
            viewModel.showLyrics()
            advanceUntilIdle()
            assertEquals(1, reads)
            assertEquals(LyricsPhase.Ready, viewModel.lyrics.value.phase)
            player.emit(queued(1))
            advanceUntilIdle()
            assertEquals(2, reads)
            assertEquals("Second", viewModel.lyrics.value.lines.single().text)
            assertEquals("ms:external:2", viewModel.lyrics.value.copyId)
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `plain text stays unsynced and a miss is empty`() = runVmTest {
        val reader = TrackLyricsReader { _, _, _ -> "one\n\ntwo" }
        val player = FakePlayerController()
        val viewModel = lyricsModel(
            rows = listOf(lyricRow("ms:external:1", "/Music/Dawn.mp3")),
            player = player,
            reader = reader,
            scheduler = testScheduler,
        )
        try {
            player.emit(queued(0))
            advanceUntilIdle()
            viewModel.showLyrics()
            advanceUntilIdle()
            assertEquals(LyricsPhase.Ready, viewModel.lyrics.value.phase)
            assertFalse(viewModel.lyrics.value.synced)
            assertEquals(listOf("one", "", "two"), viewModel.lyrics.value.lines.map { it.text })
            val emptyPlayer = FakePlayerController()
            val empty = lyricsModel(
                rows = listOf(lyricRow("ms:external:1", "/Music/Dawn.mp3")),
                player = emptyPlayer,
                reader = TrackLyricsReader { _, _, _ -> null },
                scheduler = testScheduler,
            )
            emptyPlayer.emit(queued(0))
            advanceUntilIdle()
            empty.showLyrics()
            advanceUntilIdle()
            assertEquals(LyricsPhase.Empty, empty.lyrics.value.phase)
            empty.hideLyrics()
            empty.showLyrics()
            advanceUntilIdle()
            assertEquals(LyricsPhase.Empty, empty.lyrics.value.phase)
            empty.viewModelScope.cancel()
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `telegram tracks do not read a file`() = runVmTest {
        var reads = 0
        val reader = TrackLyricsReader { _, _, _ ->
            reads += 1
            "[00:01.00]Nope"
        }
        val player = FakePlayerController()
        val row = lyricRow("tg:device:1:2", "/ignored.mp3", telegram = true)
        val viewModel = lyricsModel(
            rows = listOf(row),
            player = player,
            reader = reader,
            scheduler = testScheduler,
        )
        try {
            player.emit(
                PlayerState(
                    queue = listOf(QueueEntry("e1", CopyId("tg:device:1:2"), QueueOrigin.Context)),
                    currentIndex = 0,
                    isPlaying = true,
                    positionMs = 0,
                    durationMs = 1_000,
                    shuffle = false,
                    repeat = RepeatMode.Off,
                    speed = 1f,
                    error = null,
                ),
            )
            advanceUntilIdle()
            viewModel.showLyrics()
            advanceUntilIdle()
            assertEquals(LyricsPhase.Empty, viewModel.lyrics.value.phase)
            assertEquals(0, reads)
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `offline only never calls lrclib and online applies immediately`() = runVmTest {
        var calls = 0
        val settings = FakeSettings()
        val player = FakePlayerController()
        val viewModel = lyricsModel(
            rows = listOf(lyricRow("ms:external:1", "/Music/Dawn.mp3")),
            player = player,
            reader = TrackLyricsReader { _, _, _ -> null },
            scheduler = testScheduler,
            settings = settings,
            online = { query ->
                calls += 1
                assertEquals("Dawn", query.title)
                assertEquals("Artist", query.artist)
                assertEquals("", query.album)
                assertEquals(180, query.durationSec)
                LrcLibOutcome.Text("[00:01.00]Online")
            },
        )
        try {
            player.emit(queued(0))
            advanceUntilIdle()
            viewModel.showLyrics()
            advanceUntilIdle()
            assertEquals(LyricsPhase.Empty, viewModel.lyrics.value.phase)
            assertEquals(false, viewModel.lyrics.value.fromLrcLib)
            assertEquals(0, calls)
            settings.setLyricsSource(LyricsSource.OfflineAndOnline)
            advanceUntilIdle()
            assertEquals(1, calls)
            assertEquals(LyricsPhase.Ready, viewModel.lyrics.value.phase)
            assertEquals(true, viewModel.lyrics.value.fromLrcLib)
            assertEquals("Online", viewModel.lyrics.value.lines.single().text)
            viewModel.hideLyrics()
            viewModel.showLyrics()
            advanceUntilIdle()
            assertEquals(1, calls)
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `telegram metadata can use a cached online lyric without reading a file`() = runVmTest {
        var reads = 0
        var calls = 0
        val settings = FakeSettings()
        settings.setLyricsSource(LyricsSource.OfflineAndOnline)
        val store = MapLyricsStore()
        store.write(
            lyricsCacheKey(LrcLibQuery("Dawn", "Artist", "", 180)),
            StoredLyrics(StoredLyricsKind.Text, 1_000L, "[00:01.00]Cached"),
        )
        val player = FakePlayerController()
        val viewModel = lyricsModel(
            rows = listOf(lyricRow("tg:device:1:2", "/ignored.mp3", telegram = true)),
            player = player,
            reader = TrackLyricsReader { _, _, _ ->
                reads += 1
                "[00:01.00]Nope"
            },
            scheduler = testScheduler,
            settings = settings,
            online = {
                calls += 1
                LrcLibOutcome.Instrumental
            },
            store = store,
        )
        try {
            player.emit(
                PlayerState(
                    queue = listOf(QueueEntry("e1", CopyId("tg:device:1:2"), QueueOrigin.Context)),
                    currentIndex = 0,
                    isPlaying = true,
                    positionMs = 0,
                    durationMs = 180_000,
                    shuffle = false,
                    repeat = RepeatMode.Off,
                    speed = 1f,
                    error = null,
                ),
            )
            advanceUntilIdle()
            viewModel.showLyrics()
            advanceUntilIdle()
            assertEquals(0, reads)
            assertEquals(0, calls)
            assertEquals(true, viewModel.lyrics.value.fromLrcLib)
            assertEquals("Cached", viewModel.lyrics.value.lines.single().text)
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }
}

private fun lyricRow(id: String, path: String, telegram: Boolean = false): LibraryRow {
    val base = sampleRow(id, "Dawn")
    return base.copy(
        copy = if (telegram) base.copy.copy(source = SourceKind.Telegram) else base.copy,
        locatorSummary = path,
    )
}

private fun lyricsModel(
    rows: List<LibraryRow>,
    player: FakePlayerController,
    reader: TrackLyricsReader,
    scheduler: TestCoroutineScheduler,
    settings: FakeSettings? = null,
    online: (suspend (LrcLibQuery) -> LrcLibOutcome)? = null,
    store: LyricsResultStore? = null,
): NowPlayingViewModel = NowPlayingViewModel(
    repository = FakeLibraryRepository(MutableStateFlow(rows)),
    player = player,
    settings = settings,
    clock = { 1_000L },
    ioDispatcher = StandardTestDispatcher(scheduler),
    lyricsReader = reader,
    lyricsOnline = online,
    lyricsStore = store,
)

private class MapLyricsStore : LyricsResultStore {
    private val values = mutableMapOf<String, StoredLyrics>()
    override fun read(key: String): StoredLyrics? = values[key]
    override fun write(key: String, value: StoredLyrics) {
        values[key] = value
    }
}

private fun queued(index: Int): PlayerState = PlayerState(
    queue = listOf(
        QueueEntry("e1", CopyId("ms:external:1"), QueueOrigin.Context),
        QueueEntry("e2", CopyId("ms:external:2"), QueueOrigin.Context),
    ),
    currentIndex = index,
    isPlaying = true,
    positionMs = 1_500,
    durationMs = 180_000,
    shuffle = false,
    repeat = RepeatMode.Off,
    speed = 1f,
    error = null,
)

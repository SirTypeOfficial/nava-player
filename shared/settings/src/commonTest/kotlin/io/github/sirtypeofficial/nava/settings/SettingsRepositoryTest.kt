// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.sirtypeofficial.nava.designsystem.NavaAnimationIntensity
import io.github.sirtypeofficial.nava.designsystem.NavaDensity
import io.github.sirtypeofficial.nava.designsystem.NavaDesignStyle
import io.github.sirtypeofficial.nava.designsystem.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class SettingsRepositoryTest {
    @Test
    fun hideDuplicatesAbsentIsOnAndExplicitValuesStay() = runTest {
        val absent = DataStoreSettingsRepository(InMemoryPreferencesStore())
        assertEquals(true, absent.hideDuplicates.first())
        assertEquals(true, absent.showTelegramSourcesPrompt.first())
        absent.setShowTelegramSourcesPrompt(false)
        assertEquals(false, absent.showTelegramSourcesPrompt.first())
        absent.setHideDuplicates(false)
        assertEquals(false, absent.hideDuplicates.first())
        absent.setHideDuplicates(true)
        assertEquals(true, absent.hideDuplicates.first())

        val hideDuplicatesKey = booleanPreferencesKey("hide_duplicates")
        val off = InMemoryPreferencesStore()
        off.updateData { prefs ->
            prefs.toMutablePreferences().apply { this[hideDuplicatesKey] = false }
        }
        assertEquals(false, DataStoreSettingsRepository(off).hideDuplicates.first())

        val on = InMemoryPreferencesStore()
        on.updateData { prefs ->
            prefs.toMutablePreferences().apply { this[hideDuplicatesKey] = true }
        }
        assertEquals(true, DataStoreSettingsRepository(on).hideDuplicates.first())
    }

    @Test
    fun lyricsSourceDefaultsOfflineAndRoundTrips() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesStore())
        assertEquals(LyricsSource.OfflineOnly, repository.lyricsSource.first())
        repository.setLyricsSource(LyricsSource.OfflineAndOnline)
        assertEquals(LyricsSource.OfflineAndOnline, repository.lyricsSource.first())
        repository.setLyricsSource(LyricsSource.OfflineOnly)
        assertEquals(LyricsSource.OfflineOnly, repository.lyricsSource.first())

        val stored = InMemoryPreferencesStore()
        stored.updateData { prefs ->
            prefs.toMutablePreferences().apply {
                this[stringPreferencesKey("lyrics_source")] = "online"
            }
        }
        assertEquals(LyricsSource.OfflineAndOnline, DataStoreSettingsRepository(stored).lyricsSource.first())

        val unknown = InMemoryPreferencesStore()
        unknown.updateData { prefs ->
            prefs.toMutablePreferences().apply {
                this[stringPreferencesKey("lyrics_source")] = "elsewhere"
            }
        }
        assertEquals(LyricsSource.OfflineOnly, DataStoreSettingsRepository(unknown).lyricsSource.first())
    }

    @Test
    fun themeDefaultsAndRoundTrip() = runTest {
        // In-memory store: many rapid writes trip the atomic file move on Windows hosts.
        val repository = DataStoreSettingsRepository(InMemoryPreferencesStore())
        assertEquals(ThemeMode.Dark, repository.themeMode.first())
        repository.setThemeMode(ThemeMode.System)
        assertEquals(ThemeMode.System, repository.themeMode.first())
        repository.setThemeMode(ThemeMode.Dark)
        assertEquals(false, repository.amoled.first())
        assertEquals(NavaDesignStyle.ImmersiveAudio, repository.designStyle.first())
        assertEquals(null, repository.accentOverride.first())
        assertEquals(NavaDensity.Comfortable, repository.density.first())
        assertEquals(NavaAnimationIntensity.DEFAULT, repository.animationIntensity.first())
        assertEquals(true, repository.artworkColors.first())

        repository.setThemeMode(ThemeMode.Dark)
        repository.setAmoled(true)
        repository.setDesignStyle(NavaDesignStyle.Fluent2)
        repository.setDensity(NavaDensity.Spacious)
        repository.setAnimationIntensity(NavaAnimationIntensity.EXPRESSIVE)
        repository.setArtworkColors(true)
        assertEquals(ThemeMode.Dark, repository.themeMode.first())
        assertEquals(true, repository.amoled.first())
        assertEquals(NavaDesignStyle.Fluent2, repository.designStyle.first())
        assertEquals(NavaDesignStyle.Fluent2.defaultGlass, repository.glassIntensity.first())
        assertEquals(NavaDensity.Spacious, repository.density.first())
        assertEquals(NavaAnimationIntensity.EXPRESSIVE, repository.animationIntensity.first())
        assertEquals(true, repository.artworkColors.first())

        val accent = 0xFF6750A4.toInt()
        repository.setAccentOverride(accent)
        assertEquals(accent, repository.accentOverride.first())
        assertEquals(NavaDesignStyle.Fluent2, repository.designStyle.first())
        repository.setAccentOverride(null)
        assertEquals(null, repository.accentOverride.first())

        repository.setThemeMode(ThemeMode.Light)
        repository.setAmoled(false)
        repository.setArtworkColors(false)
        assertEquals(ThemeMode.Light, repository.themeMode.first())
        assertEquals(false, repository.amoled.first())
        assertEquals(false, repository.artworkColors.first())
    }

    @Test
    fun themeCornerGlassAndAmoledRoundTrip() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesStore())
        assertEquals(1f, repository.cornerScale.first())
        assertEquals(0f, repository.glassIntensity.first())
        repository.setCornerScale(1.5f)
        repository.setGlassIntensity(0f)
        repository.setThemeMode(ThemeMode.Amoled)
        repository.setAmoled(true)
        assertEquals(1.5f, repository.cornerScale.first())
        assertEquals(0f, repository.glassIntensity.first())
        assertEquals(ThemeMode.Amoled, repository.themeMode.first())
        assertEquals(true, repository.amoled.first())
        repository.setCornerScale(0.1f)
        repository.setGlassIntensity(4f)
        assertEquals(0.5f, repository.cornerScale.first())
        assertEquals(1f, repository.glassIntensity.first())

        val stored = InMemoryPreferencesStore()
        stored.updateData { prefs ->
            prefs.toMutablePreferences().apply {
                this[stringPreferencesKey("theme_mode")] = "amoled"
            }
        }
        assertEquals(ThemeMode.Amoled, DataStoreSettingsRepository(stored).themeMode.first())

        val legacy = InMemoryPreferencesStore()
        legacy.updateData { prefs ->
            prefs.toMutablePreferences().apply {
                this[stringPreferencesKey("theme_source")] = "dynamic"
            }
        }
        assertEquals(NavaDesignStyle.Material3, DataStoreSettingsRepository(legacy).designStyle.first())
        val legacyAccent = InMemoryPreferencesStore()
        legacyAccent.updateData { prefs ->
            prefs.toMutablePreferences().apply {
                this[stringPreferencesKey("theme_source")] = "accent"
                this[intPreferencesKey("theme_accent")] = 0xFF20C978.toInt()
            }
        }
        assertEquals(0xFF20C978.toInt(), DataStoreSettingsRepository(legacyAccent).accentOverride.first())
        assertEquals(NavaDesignStyle.ImmersiveAudio, DataStoreSettingsRepository(legacyAccent).designStyle.first())
    }

    @Test
    fun artworkBlurAndReduceMotionRoundTrip() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesStore())
        assertEquals(0.6f, repository.artworkBlur.first())
        assertEquals(ReduceMotionMode.FollowSystem, repository.reduceMotion.first())
        repository.setArtworkBlur(1.4f)
        repository.setReduceMotion(ReduceMotionMode.On)
        assertEquals(1f, repository.artworkBlur.first())
        assertEquals(ReduceMotionMode.On, repository.reduceMotion.first())
        repository.setArtworkBlur(-0.2f)
        repository.setReduceMotion(ReduceMotionMode.Off)
        assertEquals(0f, repository.artworkBlur.first())
        assertEquals(ReduceMotionMode.Off, repository.reduceMotion.first())
        assertTrue(resolveReduceMotion(ReduceMotionMode.FollowSystem, 0f))
        assertFalse(resolveReduceMotion(ReduceMotionMode.FollowSystem, 1f))
        assertTrue(resolveReduceMotion(ReduceMotionMode.On, 1f))
        assertFalse(resolveReduceMotion(ReduceMotionMode.Off, 0f))
    }

    @Test
    fun crashReportsDefaultOffAndRoundTrip() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesStore())
        assertEquals(false, repository.crashReportsEnabled.first())
        repository.setCrashReportsEnabled(true)
        assertEquals(true, repository.crashReportsEnabled.first())
    }

    @Test
    fun autoplayDefaultsOnAndRoundTrips() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesStore())
        assertEquals(true, repository.autoplay.first())
        repository.setAutoplay(false)
        assertEquals(false, repository.autoplay.first())
        repository.setAutoplay(true)
        assertEquals(true, repository.autoplay.first())
    }

    @Test
    fun nextUpAndSongSortRoundTrip() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesStore())
        assertEquals("same_context", repository.nextUpRule.first())
        assertEquals(SongSort(), repository.songSort.first())
        repository.setNextUpRule("same_album")
        repository.setSongSort(SongSort(SongSortField.FileName, descending = true))
        assertEquals("same_album", repository.nextUpRule.first())
        assertEquals(SongSort(SongSortField.FileName, descending = true), repository.songSort.first())
        assertEquals(FolderSort.NameAsc, repository.folderSort.first())
        repository.setFolderSort(FolderSort.SongCount)
        repository.setSongSort(SongSort(SongSortField.Folder, descending = false))
        assertEquals(FolderSort.SongCount, repository.folderSort.first())
        assertEquals(SongSort(SongSortField.Folder, descending = false), repository.songSort.first())
        repository.setSongSort(SongSort(SongSortField.PlayCount, descending = true))
        assertEquals(SongSort(SongSortField.PlayCount, descending = true), repository.songSort.first())
        repository.setSongSort(SongSort(SongSortField.LastPlayed, descending = false))
        assertEquals(SongSort(SongSortField.LastPlayed, descending = false), repository.songSort.first())
    }

    @Test
    fun listSortIsStoredPerKeyAndSongsShareTheSongSort() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesStore())
        assertEquals(SongSort(), repository.listSort("songs").first())
        assertEquals(null, repository.listSort("album:1").first())
        assertEquals(null, repository.listSort("smart:recently_played").first())
        repository.setListSort("album:1", SongSort(SongSortField.Artist, descending = true))
        repository.setListSort("playlist:9", SongSort(SongSortField.Duration, descending = false))
        repository.setListSort("smart:recently_played", SongSort(SongSortField.PlayCount, descending = true))
        repository.setListSort("folder:Music/Rock", SongSort(SongSortField.FileName, descending = false))
        repository.setListSort("album:a=b", SongSort(SongSortField.Folder, descending = true))
        assertEquals(SongSort(SongSortField.Artist, descending = true), repository.listSort("album:1").first())
        assertEquals(SongSort(SongSortField.Duration, descending = false), repository.listSort("playlist:9").first())
        assertEquals(
            SongSort(SongSortField.PlayCount, descending = true),
            repository.listSort("smart:recently_played").first(),
        )
        assertEquals(SongSort(SongSortField.FileName, descending = false), repository.listSort("folder:Music/Rock").first())
        assertEquals(SongSort(SongSortField.Folder, descending = true), repository.listSort("album:a=b").first())
        assertEquals(SongSort(), repository.songSort.first())
        repository.setListSort("songs", SongSort(SongSortField.Album, descending = true))
        assertEquals(SongSort(SongSortField.Album, descending = true), repository.songSort.first())
        assertEquals(SongSort(SongSortField.Album, descending = true), repository.listSort("songs").first())
        assertEquals(SongSort(SongSortField.Artist, descending = true), repository.listSort("album:1").first())
        repository.setSongSort(SongSort(SongSortField.Title, descending = false))
        assertEquals(SongSort(), repository.listSort("songs").first())
        assertEquals(SongSort(SongSortField.Duration, descending = false), repository.listSort("playlist:9").first())
    }

    @Test
    fun telegramChatsAndCursorsRoundTrip() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesStore())
        assertEquals(emptySet(), repository.telegramChatIds.first())
        assertEquals(emptyMap(), repository.telegramSyncCursors.first())
        assertEquals(false, repository.telegramHadSession.first())
        repository.setTelegramHadSession(true)
        repository.setTelegramChatIds(setOf(-100L, 7L))
        repository.setTelegramSyncCursor(-100L, 42L)
        repository.setTelegramSyncCursor(7L, 9L)
        assertEquals(setOf(-100L, 7L), repository.telegramChatIds.first())
        assertEquals(mapOf(-100L to 42L, 7L to 9L), repository.telegramSyncCursors.first())
        repository.clearTelegramSyncCursor(7L)
        assertEquals(mapOf(-100L to 42L), repository.telegramSyncCursors.first())
        repository.clearTelegramLibraryState()
        assertEquals(emptySet(), repository.telegramChatIds.first())
        assertEquals(emptyMap(), repository.telegramSyncCursors.first())
        assertEquals(true, repository.telegramHadSession.first())
        repository.setTelegramHadSession(false)
        assertEquals(false, repository.telegramHadSession.first())
    }

    @Test
    fun audioLibraryAndHistoryRoundTrip() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesStore())
        assertEquals(AudioSettings(), repository.audioSettings.first())
        assertEquals(LibraryScanFilter(), repository.libraryScan.first())
        assertEquals(true, repository.pauseOnBecomingNoisy.first())
        assertEquals(emptyList(), repository.searchHistory.first())

        repository.setAudioSettings(
            AudioSettings(
                replayGain = ReplayGainMode.Album,
                preampDb = 8f,
                preventClipping = false,
                equalizerEnabled = true,
                equalizerPreset = 2,
                equalizerBands = listOf(-100, 400),
                skipSilence = true,
                speed = 0.25f,
                pitch = 3f,
                crossfadeSeconds = 20,
                normalizeUntagged = false,
            ),
        )
        repository.setEqualizerCatalog(
            EqualizerCatalog(presets = listOf("Flat", "Rock"), bandCount = 5, levelMin = -1_500, levelMax = 1_500),
        )
        repository.setLibraryScan(
            LibraryScanFilter(
                minDuration = MinTrackDuration.Off,
                includeFolders = setOf("/Music/"),
                excludeFolders = setOf("Podcasts"),
            ),
        )
        repository.setPauseOnBecomingNoisy(false)
        repository.rememberSearch(" Night ")
        repository.rememberSearch("Day")
        repository.rememberSearch("night")

        val audio = repository.audioSettings.first()
        assertEquals(ReplayGainMode.Album, audio.replayGain)
        assertEquals(6f, audio.preampDb)
        assertEquals(false, audio.preventClipping)
        assertEquals(true, audio.equalizerEnabled)
        assertEquals(2, audio.equalizerPreset)
        assertEquals(listOf(-100, 400), audio.equalizerBands)
        assertEquals(true, audio.skipSilence)
        assertEquals(0.5f, audio.speed)
        assertEquals(2f, audio.pitch)
        assertEquals(12, audio.crossfadeSeconds)
        assertEquals(false, audio.normalizeUntagged)
        assertEquals(
            EqualizerCatalog(presets = listOf("Flat", "Rock"), bandCount = 5, levelMin = -1_500, levelMax = 1_500),
            repository.equalizerCatalog.first(),
        )
        assertEquals(
            LibraryScanFilter(
                minDuration = MinTrackDuration.Off,
                includeFolders = setOf("Music"),
                excludeFolders = setOf("Podcasts"),
            ),
            repository.libraryScan.first(),
        )
        assertEquals(false, repository.pauseOnBecomingNoisy.first())
        assertEquals(RowSwipeSettings(), repository.rowSwipe.first())
        repository.setRowSwipe(RowSwipeSettings(towardEnd = RowSwipeAction.Hide, towardStart = RowSwipeAction.None))
        assertEquals(
            RowSwipeSettings(towardEnd = RowSwipeAction.Hide, towardStart = RowSwipeAction.None),
            repository.rowSwipe.first(),
        )
        assertEquals(listOf("night", "Day"), repository.searchHistory.first())
        repository.removeSearch("day")
        assertEquals(listOf("night"), repository.searchHistory.first())
        repository.clearSearchHistory()
        assertEquals(emptyList(), repository.searchHistory.first())
    }

    @Test
    fun sleepTimerPreferenceRoundTrip() = runTest {
        val repository = DataStoreSettingsRepository(InMemoryPreferencesStore())
        assertEquals(SleepTimerPreference(), repository.sleepTimer.first())
        repository.setSleepTimer(SleepTimerPreference(minutes = 90, endOfTrack = false, fade = true))
        assertEquals(SleepTimerPreference(minutes = 90, fade = true), repository.sleepTimer.first())
        repository.setSleepTimer(SleepTimerPreference(minutes = 0, endOfTrack = true, fade = false))
        assertEquals(SleepTimerPreference(minutes = 1, endOfTrack = true, fade = false), repository.sleepTimer.first())
        repository.setSleepTimer(SleepTimerPreference(minutes = 400, endOfTrack = false, fade = true))
        assertEquals(SleepTimerPreference(minutes = 360, fade = true), repository.sleepTimer.first())
    }

    @Test
    fun searchPrefixChainIsClearedOnce() = runTest {
        val store = InMemoryPreferencesStore()
        val history = stringPreferencesKey("search_history")
        store.updateData { prefs ->
            prefs.toMutablePreferences().apply {
                this[history] = encodeSearchHistory(listOf("ALZ", "AL", "A"))
            }
        }
        val repository = DataStoreSettingsRepository(store)
        assertEquals(listOf("ALZ"), repository.searchHistory.first())
        repository.migrateSearchHistory()
        assertEquals(listOf("ALZ"), repository.searchHistory.first())
        repository.rememberSearch("AL")
        assertEquals(listOf("AL", "ALZ"), repository.searchHistory.first())
        repository.rememberSearch("café")
        repository.rememberSearch("cafe")
        assertEquals(listOf("cafe", "AL", "ALZ"), repository.searchHistory.first())
    }
}

private class InMemoryPreferencesStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())
    override val data: Flow<Preferences> = state

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        val next = transform(state.value)
        state.value = next
        return next
    }
}

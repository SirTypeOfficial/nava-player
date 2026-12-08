// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.sirtypeofficial.nava.designsystem.NavaAnimationIntensity
import io.github.sirtypeofficial.nava.designsystem.NavaCornerScale
import io.github.sirtypeofficial.nava.designsystem.NavaDensity
import io.github.sirtypeofficial.nava.designsystem.NavaDesignStyle
import io.github.sirtypeofficial.nava.designsystem.NavaGlassIntensity
import io.github.sirtypeofficial.nava.designsystem.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

interface SettingsRepository {
    val hideDuplicates: Flow<Boolean>
    suspend fun setHideDuplicates(enabled: Boolean)

    val themeMode: Flow<ThemeMode>
    suspend fun setThemeMode(mode: ThemeMode)

    val amoled: Flow<Boolean>
    suspend fun setAmoled(enabled: Boolean)

    val designStyle: Flow<NavaDesignStyle>
    suspend fun setDesignStyle(style: NavaDesignStyle)

    /** Null keeps the style primary. */
    val accentOverride: Flow<Int?>
    suspend fun setAccentOverride(argb: Int?)

    val density: Flow<NavaDensity>
    suspend fun setDensity(density: NavaDensity)

    /** One of 0, 0.6, 1, or 1.25. */
    val animationIntensity: Flow<Float>
    suspend fun setAnimationIntensity(intensity: Float)

    val artworkColors: Flow<Boolean>
    suspend fun setArtworkColors(enabled: Boolean)

    /** 0..1. Default 0.6. */
    val artworkBlur: Flow<Float>
    suspend fun setArtworkBlur(amount: Float)

    val reduceMotion: Flow<ReduceMotionMode>
    suspend fun setReduceMotion(mode: ReduceMotionMode)

    /** 0.5, 1.0, or 1.5. Default 1.0. */
    val cornerScale: Flow<Float>
    suspend fun setCornerScale(scale: Float)

    /** 0..1. Default 0, which is no glass. */
    val glassIntensity: Flow<Float>
    suspend fun setGlassIntensity(amount: Float)

    val crashReportsEnabled: Flow<Boolean>
    suspend fun setCrashReportsEnabled(enabled: Boolean)

    val nextUpRule: Flow<String>
    suspend fun setNextUpRule(value: String)

    /** When the queue ends, follow the next-up rule. Default on. */
    val autoplay: Flow<Boolean>
    suspend fun setAutoplay(enabled: Boolean)

    val songSort: Flow<SongSort>
    suspend fun setSongSort(sort: SongSort)

    /**
     * Sort for one list. [key] `songs` is [songSort]. Any other key is absent until saved.
     * Examples: `album:<id>`, `playlist:<id>`, `smart:recently_played`, `folder:<path>`.
     */
    fun listSort(key: String): Flow<SongSort?> = flowOf(null)

    suspend fun setListSort(key: String, sort: SongSort) {}

    val folderSort: Flow<FolderSort>
    suspend fun setFolderSort(sort: FolderSort)

    val telegramChatIds: Flow<Set<Long>>
    suspend fun setTelegramChatIds(ids: Set<Long>)

    val telegramSyncCursors: Flow<Map<Long, Long>>
    suspend fun setTelegramSyncCursor(chatId: Long, messageId: Long)
    suspend fun clearTelegramSyncCursor(chatId: Long)
    suspend fun clearTelegramLibraryState()

    val telegramHadSession: Flow<Boolean>
    suspend fun setTelegramHadSession(had: Boolean)

    /** Home card that links to Settings › Sources. Absent means show it once. */
    val showTelegramSourcesPrompt: Flow<Boolean>
    suspend fun setShowTelegramSourcesPrompt(show: Boolean)

    val audioSettings: Flow<AudioSettings>
    suspend fun setAudioSettings(value: AudioSettings)

    val libraryScan: Flow<LibraryScanFilter>
    suspend fun setLibraryScan(value: LibraryScanFilter)

    val pauseOnBecomingNoisy: Flow<Boolean>
    suspend fun setPauseOnBecomingNoisy(enabled: Boolean)

    val lyricsSource: Flow<LyricsSource>
    suspend fun setLyricsSource(source: LyricsSource)

    val rowSwipe: Flow<RowSwipeSettings>
    suspend fun setRowSwipe(value: RowSwipeSettings)

    val equalizerCatalog: Flow<EqualizerCatalog>
    suspend fun setEqualizerCatalog(value: EqualizerCatalog)

    val searchHistory: Flow<List<String>>
    suspend fun rememberSearch(query: String)
    suspend fun removeSearch(query: String)
    suspend fun clearSearchHistory()
    suspend fun migrateSearchHistory()

    val searchPicks: Flow<List<String>> get() = flowOf(emptyList())
    suspend fun rememberSearchPick(copyId: String) {}
    suspend fun removeSearchPick(copyId: String) {}
    suspend fun clearSearchPicks() {}

    val sleepTimer: Flow<SleepTimerPreference>
    suspend fun setSleepTimer(value: SleepTimerPreference)
}

enum class ReduceMotionMode {
    FollowSystem,
    On,
    Off,
}

fun ReduceMotionMode.storageKey(): String = when (this) {
    ReduceMotionMode.FollowSystem -> "system"
    ReduceMotionMode.On -> "on"
    ReduceMotionMode.Off -> "off"
}

fun reduceMotionModeOf(value: String?): ReduceMotionMode = when (value) {
    "on" -> ReduceMotionMode.On
    "off" -> ReduceMotionMode.Off
    else -> ReduceMotionMode.FollowSystem
}

/** On is always reduced. Off never is. Follow system is reduced when the animator scale is 0. */
fun resolveReduceMotion(mode: ReduceMotionMode, animatorScale: Float): Boolean = when (mode) {
    ReduceMotionMode.On -> true
    ReduceMotionMode.Off -> false
    ReduceMotionMode.FollowSystem -> animatorScale <= 0f
}

enum class SongSortField {
    Title,
    Artist,
    Album,
    DateAdded,
    PlayCount,
    Duration,
    LastPlayed,
    FileName,
    Folder,
}

enum class FolderSort { NameAsc, NameDesc, SongCount, RecentlyAdded }

data class SongSort(
    val field: SongSortField = SongSortField.Title,
    val descending: Boolean = false,
) {
    fun token(): String = "${field.storageKey()}:${if (descending) "desc" else "asc"}"
}

fun SongSortField.storageKey(): String = when (this) {
    SongSortField.Title -> "title"
    SongSortField.Artist -> "artist"
    SongSortField.Album -> "album"
    SongSortField.DateAdded -> "date_added"
    SongSortField.PlayCount -> "play_count"
    SongSortField.Duration -> "duration"
    SongSortField.LastPlayed -> "last_played"
    SongSortField.FileName -> "file_name"
    SongSortField.Folder -> "folder"
}

fun songSortFieldOf(value: String?): SongSortField = when (value) {
    "artist" -> SongSortField.Artist
    "album" -> SongSortField.Album
    "date_added" -> SongSortField.DateAdded
    "play_count" -> SongSortField.PlayCount
    "duration" -> SongSortField.Duration
    "last_played" -> SongSortField.LastPlayed
    "file_name" -> SongSortField.FileName
    "folder" -> SongSortField.Folder
    else -> SongSortField.Title
}

fun FolderSort.storageKey(): String = when (this) {
    FolderSort.NameAsc -> "name_asc"
    FolderSort.NameDesc -> "name_desc"
    FolderSort.SongCount -> "song_count"
    FolderSort.RecentlyAdded -> "recently_added"
}

fun folderSortOf(value: String?): FolderSort = when (value) {
    "name_desc" -> FolderSort.NameDesc
    "song_count" -> FolderSort.SongCount
    "recently_added" -> FolderSort.RecentlyAdded
    else -> FolderSort.NameAsc
}

class DataStoreSettingsRepository(
    private val store: DataStore<Preferences>,
) : SettingsRepository {
    // The key is written only in setHideDuplicates. Absence means this install never
    // touched the switch (including upgrades from the old off default), so it reads as on.
    // A stored false or true is kept. No separate migration flag: nothing wrote the old default.
    override val hideDuplicates: Flow<Boolean> = store.data.map { prefs -> prefs[HIDE_DUPLICATES] ?: true }

    override suspend fun setHideDuplicates(enabled: Boolean) {
        store.edit { prefs -> prefs[HIDE_DUPLICATES] = enabled }
    }

    override val themeMode: Flow<ThemeMode> = store.data.map { prefs -> themeModeOf(prefs[THEME_MODE]) }

    override suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { prefs -> prefs[THEME_MODE] = mode.storageKey() }
    }

    override val amoled: Flow<Boolean> = store.data.map { prefs -> prefs[AMOLED] ?: false }

    override suspend fun setAmoled(enabled: Boolean) {
        store.edit { prefs -> prefs[AMOLED] = enabled }
    }

    override val designStyle: Flow<NavaDesignStyle> = store.data.map { prefs -> prefs.designStyle() }

    override suspend fun setDesignStyle(style: NavaDesignStyle) {
        store.edit { prefs ->
            prefs[THEME_STYLE] = style.id
            prefs[GLASS_INTENSITY] = style.defaultGlass
        }
    }

    override val accentOverride: Flow<Int?> = store.data.map { prefs -> prefs.accentOverride() }

    override suspend fun setAccentOverride(argb: Int?) {
        store.edit { prefs ->
            if (argb == null) {
                prefs[ACCENT_ON] = false
                prefs.remove(THEME_ACCENT)
            } else {
                prefs[ACCENT_ON] = true
                prefs[THEME_ACCENT] = argb
            }
        }
    }

    override val density: Flow<NavaDensity> = store.data.map { prefs -> NavaDensity.fromId(prefs[DENSITY]) }

    override suspend fun setDensity(density: NavaDensity) {
        store.edit { prefs -> prefs[DENSITY] = density.id }
    }

    override val animationIntensity: Flow<Float> =
        store.data.map { prefs -> animationIntensityOf(prefs[ANIMATION_INTENSITY]) }

    override suspend fun setAnimationIntensity(intensity: Float) {
        store.edit { prefs -> prefs[ANIMATION_INTENSITY] = NavaAnimationIntensity.nearest(intensity) }
    }

    // Absence means on, including an install that never stored the switch.
    // A stored false or true is kept.
    override val artworkColors: Flow<Boolean> = store.data.map { prefs -> prefs[ARTWORK_COLORS] ?: true }

    override suspend fun setArtworkColors(enabled: Boolean) {
        store.edit { prefs -> prefs[ARTWORK_COLORS] = enabled }
    }

    override val artworkBlur: Flow<Float> = store.data.map { prefs -> artworkBlurOf(prefs[ARTWORK_BLUR]) }

    override suspend fun setArtworkBlur(amount: Float) {
        store.edit { prefs -> prefs[ARTWORK_BLUR] = artworkBlurOf(amount) }
    }

    override val reduceMotion: Flow<ReduceMotionMode> =
        store.data.map { prefs -> reduceMotionModeOf(prefs[REDUCE_MOTION]) }

    override suspend fun setReduceMotion(mode: ReduceMotionMode) {
        store.edit { prefs -> prefs[REDUCE_MOTION] = mode.storageKey() }
    }

    override val cornerScale: Flow<Float> = store.data.map { prefs -> cornerScaleOf(prefs[CORNER_SCALE]) }

    override suspend fun setCornerScale(scale: Float) {
        store.edit { prefs -> prefs[CORNER_SCALE] = cornerScaleOf(scale) }
    }

    override val glassIntensity: Flow<Float> = store.data.map { prefs -> glassIntensityOf(prefs[GLASS_INTENSITY]) }

    override suspend fun setGlassIntensity(amount: Float) {
        store.edit { prefs -> prefs[GLASS_INTENSITY] = glassIntensityOf(amount) }
    }

    override val crashReportsEnabled: Flow<Boolean> =
        store.data.map { prefs -> prefs[CRASH_REPORTS] ?: false }

    override suspend fun setCrashReportsEnabled(enabled: Boolean) {
        store.edit { prefs -> prefs[CRASH_REPORTS] = enabled }
    }

    override val nextUpRule: Flow<String> = store.data.map { prefs -> prefs[NEXT_UP] ?: "same_context" }

    override suspend fun setNextUpRule(value: String) {
        store.edit { prefs -> prefs[NEXT_UP] = value }
    }

    override val autoplay: Flow<Boolean> = store.data.map { prefs -> prefs[AUTOPLAY] ?: true }

    override suspend fun setAutoplay(enabled: Boolean) {
        store.edit { prefs -> prefs[AUTOPLAY] = enabled }
    }

    override val songSort: Flow<SongSort> = store.data.map { prefs ->
        SongSort(songSortFieldOf(prefs[SONG_SORT]), prefs[SONG_SORT_DESC] ?: false)
    }

    override suspend fun setSongSort(sort: SongSort) {
        store.edit { prefs ->
            prefs[SONG_SORT] = sort.field.storageKey()
            prefs[SONG_SORT_DESC] = sort.descending
        }
    }

    override fun listSort(key: String): Flow<SongSort?> = store.data.map { prefs ->
        if (key == SONGS_LIST_KEY) {
            SongSort(songSortFieldOf(prefs[SONG_SORT]), prefs[SONG_SORT_DESC] ?: false)
        } else {
            decodeListSorts(prefs[LIST_SORTS])[key]
        }
    }

    override suspend fun setListSort(key: String, sort: SongSort) {
        if (key == SONGS_LIST_KEY) {
            setSongSort(sort)
            return
        }
        store.edit { prefs ->
            val saved = decodeListSorts(prefs[LIST_SORTS]).toMutableMap()
            saved[key] = sort
            prefs[LIST_SORTS] = encodeListSorts(saved)
        }
    }

    override val folderSort: Flow<FolderSort> = store.data.map { prefs -> folderSortOf(prefs[FOLDER_SORT]) }

    override suspend fun setFolderSort(sort: FolderSort) {
        store.edit { prefs -> prefs[FOLDER_SORT] = sort.storageKey() }
    }

    override val telegramChatIds: Flow<Set<Long>> = store.data.map { prefs ->
        prefs[TELEGRAM_CHATS].orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
    }

    override suspend fun setTelegramChatIds(ids: Set<Long>) {
        store.edit { prefs -> prefs[TELEGRAM_CHATS] = ids.map { it.toString() }.toSet() }
    }

    override val telegramSyncCursors: Flow<Map<Long, Long>> =
        store.data.map { prefs -> decodeCursors(prefs[TELEGRAM_CURSORS]) }

    override suspend fun setTelegramSyncCursor(chatId: Long, messageId: Long) {
        store.edit { prefs ->
            val next = decodeCursors(prefs[TELEGRAM_CURSORS]).toMutableMap()
            next[chatId] = messageId
            prefs[TELEGRAM_CURSORS] = encodeCursors(next)
        }
    }

    override suspend fun clearTelegramSyncCursor(chatId: Long) {
        store.edit { prefs ->
            val next = decodeCursors(prefs[TELEGRAM_CURSORS]).toMutableMap()
            next.remove(chatId)
            prefs[TELEGRAM_CURSORS] = encodeCursors(next)
        }
    }

    override suspend fun clearTelegramLibraryState() {
        store.edit { prefs ->
            prefs.remove(TELEGRAM_CHATS)
            prefs.remove(TELEGRAM_CURSORS)
        }
    }

    override val telegramHadSession: Flow<Boolean> =
        store.data.map { prefs -> prefs[TELEGRAM_HAD_SESSION] ?: false }

    override suspend fun setTelegramHadSession(had: Boolean) {
        store.edit { prefs -> prefs[TELEGRAM_HAD_SESSION] = had }
    }

    override val showTelegramSourcesPrompt: Flow<Boolean> =
        store.data.map { prefs -> prefs[SHOW_TELEGRAM_SOURCES] ?: true }

    override suspend fun setShowTelegramSourcesPrompt(show: Boolean) {
        store.edit { prefs -> prefs[SHOW_TELEGRAM_SOURCES] = show }
    }

    override val audioSettings: Flow<AudioSettings> = store.data.map { prefs -> prefs.toAudioSettings() }

    override suspend fun setAudioSettings(value: AudioSettings) {
        val stored = value.normalized()
        store.edit { prefs ->
            prefs[RG_MODE] = stored.replayGain.storageKey()
            prefs[RG_PREAMP] = preampToStored(stored.preampDb)
            prefs[RG_CLIP] = stored.preventClipping
            prefs[NORMALIZE_UNTAGGED] = stored.normalizeUntagged
            prefs[EQ_ENABLED] = stored.equalizerEnabled
            prefs[EQ_PRESET] = stored.equalizerPreset
            prefs[EQ_BANDS] = encodeBands(stored.equalizerBands)
            prefs[SKIP_SILENCE] = stored.skipSilence
            prefs[SPEED] = rateToStored(stored.speed)
            prefs[PITCH] = rateToStored(stored.pitch)
            prefs[CROSSFADE] = stored.crossfadeSeconds
        }
    }

    override val libraryScan: Flow<LibraryScanFilter> = store.data.map { prefs -> prefs.toLibraryScan() }

    override suspend fun setLibraryScan(value: LibraryScanFilter) {
        val stored = value.normalized()
        store.edit { prefs ->
            prefs[MIN_DURATION] = stored.minDuration.storageKey()
            prefs[INCLUDE_FOLDERS] = stored.includeFolders
            prefs[EXCLUDE_FOLDERS] = stored.excludeFolders
        }
    }

    override val pauseOnBecomingNoisy: Flow<Boolean> =
        store.data.map { prefs -> prefs[PAUSE_NOISY] ?: true }

    override suspend fun setPauseOnBecomingNoisy(enabled: Boolean) {
        store.edit { prefs -> prefs[PAUSE_NOISY] = enabled }
    }

    override val lyricsSource: Flow<LyricsSource> =
        store.data.map { prefs -> lyricsSourceOf(prefs[LYRICS_SOURCE]) }

    override suspend fun setLyricsSource(source: LyricsSource) {
        store.edit { prefs -> prefs[LYRICS_SOURCE] = source.storageKey() }
    }

    override val rowSwipe: Flow<RowSwipeSettings> = store.data.map { prefs -> prefs.toRowSwipe() }

    override suspend fun setRowSwipe(value: RowSwipeSettings) {
        store.edit { prefs ->
            prefs[SWIPE_END] = value.towardEnd.storageKey()
            prefs[SWIPE_START] = value.towardStart.storageKey()
        }
    }

    override val equalizerCatalog: Flow<EqualizerCatalog> =
        store.data.map { prefs -> prefs.toEqualizerCatalog() }

    override suspend fun setEqualizerCatalog(value: EqualizerCatalog) {
        store.edit { prefs ->
            prefs[EQ_PRESET_NAMES] = encodePresets(value.presets)
            prefs[EQ_BAND_COUNT] = value.bandCount
            prefs[EQ_LEVEL_MIN] = value.levelMin
            prefs[EQ_LEVEL_MAX] = value.levelMax
        }
    }

    override val searchHistory: Flow<List<String>> =
        store.data.map { prefs ->
            searchHistoryForDisplay(
                decodeSearchHistory(prefs[SEARCH_HISTORY]),
                prefs[SEARCH_HISTORY_PREFIXES_DROPPED] == true,
            )
        }

    override suspend fun rememberSearch(query: String) {
        store.edit { prefs ->
            migrateSearchPrefixes(prefs)
            val next = rememberSearchQuery(decodeSearchHistory(prefs[SEARCH_HISTORY]), query)
            prefs[SEARCH_HISTORY] = encodeSearchHistory(next)
        }
    }

    override suspend fun removeSearch(query: String) {
        store.edit { prefs ->
            migrateSearchPrefixes(prefs)
            val next = removeSearchQuery(decodeSearchHistory(prefs[SEARCH_HISTORY]), query)
            if (next.isEmpty()) prefs.remove(SEARCH_HISTORY) else prefs[SEARCH_HISTORY] = encodeSearchHistory(next)
        }
    }

    override suspend fun clearSearchHistory() {
        store.edit { prefs ->
            prefs.remove(SEARCH_HISTORY)
            prefs[SEARCH_HISTORY_PREFIXES_DROPPED] = true
        }
    }

    override suspend fun migrateSearchHistory() {
        store.edit { prefs -> migrateSearchPrefixes(prefs) }
    }

    private val searchPicksKey = stringPreferencesKey("search_picked_songs")

    override val searchPicks: Flow<List<String>> = store.data.map { decodeSearchHistory(it[searchPicksKey]) }

    override suspend fun rememberSearchPick(copyId: String) {
        store.edit { prefs ->
            val next = SearchPicks.remember(decodeSearchHistory(prefs[searchPicksKey]), copyId)
            prefs[searchPicksKey] = encodeSearchHistory(next)
        }
    }

    override suspend fun removeSearchPick(copyId: String) {
        store.edit { prefs ->
            val next = SearchPicks.remove(decodeSearchHistory(prefs[searchPicksKey]), copyId)
            if (next.isEmpty()) prefs.remove(searchPicksKey) else prefs[searchPicksKey] = encodeSearchHistory(next)
        }
    }

    override suspend fun clearSearchPicks() {
        store.edit { prefs -> prefs.remove(searchPicksKey) }
    }

    override val sleepTimer: Flow<SleepTimerPreference> = store.data.map { prefs -> prefs.toSleepTimer() }

    override suspend fun setSleepTimer(value: SleepTimerPreference) {
        val stored = value.normalized()
        store.edit { prefs ->
            prefs[SLEEP_MINUTES] = stored.minutes
            prefs[SLEEP_END] = stored.endOfTrack
            prefs[SLEEP_FADE] = stored.fade
        }
    }

}

private val HIDE_DUPLICATES = booleanPreferencesKey("hide_duplicates")
private val THEME_MODE = stringPreferencesKey("theme_mode")
private val AMOLED = booleanPreferencesKey("amoled")
private val THEME_SOURCE = stringPreferencesKey("theme_source")
private val THEME_STYLE = stringPreferencesKey("theme_style")
private val THEME_ACCENT = intPreferencesKey("theme_accent")
private val ACCENT_ON = booleanPreferencesKey("accent_override")
private val DENSITY = stringPreferencesKey("density")
private val ANIMATION_INTENSITY = floatPreferencesKey("animation_intensity")
private val ARTWORK_COLORS = booleanPreferencesKey("artwork_colors")
private val ARTWORK_BLUR = floatPreferencesKey("artwork_blur")
private val REDUCE_MOTION = stringPreferencesKey("reduce_motion")
private val CORNER_SCALE = floatPreferencesKey("corner_scale")
private val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")

private fun artworkBlurOf(value: Float?): Float {
    val amount = value ?: 0.6f
    if (!amount.isFinite()) return 0.6f
    return amount.coerceIn(0f, 1f)
}

private fun cornerScaleOf(value: Float?): Float {
    val scale = value ?: NavaCornerScale.DEFAULT
    if (!scale.isFinite()) return NavaCornerScale.DEFAULT
    return NavaCornerScale.clamp(scale)
}

private fun glassIntensityOf(value: Float?): Float {
    val amount = value ?: NavaGlassIntensity.DEFAULT
    if (!amount.isFinite()) return NavaGlassIntensity.DEFAULT
    return NavaGlassIntensity.clamp(amount)
}

private val CRASH_REPORTS = booleanPreferencesKey("crash_reports_enabled")
private val NEXT_UP = stringPreferencesKey("next_up_rule")
private val AUTOPLAY = booleanPreferencesKey("autoplay")
private val SONG_SORT = stringPreferencesKey("song_sort")
private val SONG_SORT_DESC = booleanPreferencesKey("song_sort_desc")
private val LIST_SORTS = stringPreferencesKey("list_sorts")

/** Same string as [io.github.sirtypeofficial.nava.library.ListSortKeys.SONGS]. Settings does not depend on library. */
private const val SONGS_LIST_KEY = "songs"

internal fun encodeListSorts(sorts: Map<String, SongSort>): String = buildString {
    for ((key, sort) in sorts.entries.sortedBy { it.key }) {
        val token = sort.token()
        append(key.length).append(':').append(key)
        append(token.length).append(':').append(token)
        append(';')
    }
}

internal fun decodeListSorts(raw: String?): Map<String, SongSort> {
    if (raw.isNullOrEmpty()) return emptyMap()
    val out = linkedMapOf<String, SongSort>()
    var index = 0
    while (index < raw.length) {
        val key = readListSortField(raw, index) ?: return out
        index = key.second
        val token = readListSortField(raw, index) ?: return out
        index = token.second
        if (index < raw.length && raw[index] == ';') index++
        val sort = songSortOfToken(token.first) ?: continue
        out[key.first] = sort
    }
    return out
}

private fun readListSortField(raw: String, start: Int): Pair<String, Int>? {
    val colon = raw.indexOf(':', start)
    if (colon < 0) return null
    val length = raw.substring(start, colon).toIntOrNull() ?: return null
    if (length < 0) return null
    val from = colon + 1
    val to = from + length
    if (to > raw.length) return null
    return raw.substring(from, to) to to
}

private fun songSortOfToken(token: String): SongSort? {
    val split = token.lastIndexOf(':')
    if (split <= 0) return null
    val fieldKey = token.substring(0, split)
    val direction = token.substring(split + 1)
    if (direction != "asc" && direction != "desc") return null
    val known = when (fieldKey) {
        "title", "artist", "album", "date_added", "play_count",
        "duration", "last_played", "file_name", "folder",
        -> true
        else -> false
    }
    if (!known) return null
    return SongSort(songSortFieldOf(fieldKey), direction == "desc")
}
private val FOLDER_SORT = stringPreferencesKey("folder_sort")
private val TELEGRAM_CHATS = stringSetPreferencesKey("telegram_music_chats")
private val TELEGRAM_CURSORS = stringPreferencesKey("telegram_sync_cursors")
private val TELEGRAM_HAD_SESSION = booleanPreferencesKey("telegram_had_session")
private val SHOW_TELEGRAM_SOURCES = booleanPreferencesKey("show_telegram_sources_prompt")
private val RG_MODE = stringPreferencesKey("replay_gain_mode")
private val RG_PREAMP = intPreferencesKey("replay_gain_preamp_centi")
private val RG_CLIP = booleanPreferencesKey("replay_gain_prevent_clip")
private val NORMALIZE_UNTAGGED = booleanPreferencesKey("normalize_untagged")
private val EQ_ENABLED = booleanPreferencesKey("equalizer_enabled")
private val EQ_PRESET = intPreferencesKey("equalizer_preset")
private val EQ_BANDS = stringPreferencesKey("equalizer_bands")
private val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
private val SPEED = intPreferencesKey("playback_speed_milli")
private val PITCH = intPreferencesKey("playback_pitch_milli")
private val MIN_DURATION = stringPreferencesKey("min_track_duration")
private val INCLUDE_FOLDERS = stringSetPreferencesKey("library_include_folders")
private val EXCLUDE_FOLDERS = stringSetPreferencesKey("library_exclude_folders")
private val PAUSE_NOISY = booleanPreferencesKey("pause_on_becoming_noisy")
private val LYRICS_SOURCE = stringPreferencesKey("lyrics_source")
private val SWIPE_END = stringPreferencesKey("row_swipe_end")
private val SWIPE_START = stringPreferencesKey("row_swipe_start")

private fun Preferences.toRowSwipe(): RowSwipeSettings = RowSwipeSettings(
    towardEnd = rowSwipeActionOf(this[SWIPE_END], RowSwipeAction.Like),
    towardStart = rowSwipeActionOf(this[SWIPE_START], RowSwipeAction.AddToQueue),
)
private val SEARCH_HISTORY = stringPreferencesKey("search_history")
private val SEARCH_HISTORY_PREFIXES_DROPPED = booleanPreferencesKey("search_history_prefixes_dropped")

private fun migrateSearchPrefixes(prefs: MutablePreferences) {
    if (prefs[SEARCH_HISTORY_PREFIXES_DROPPED] == true) return
    val cleaned = dropSearchPrefixesOfNewer(decodeSearchHistory(prefs[SEARCH_HISTORY]))
    if (cleaned.isEmpty()) prefs.remove(SEARCH_HISTORY) else prefs[SEARCH_HISTORY] = encodeSearchHistory(cleaned)
    prefs[SEARCH_HISTORY_PREFIXES_DROPPED] = true
}
private val CROSSFADE = intPreferencesKey("crossfade_seconds")
private val SLEEP_MINUTES = intPreferencesKey("sleep_timer_minutes")
private val SLEEP_END = booleanPreferencesKey("sleep_timer_end_of_track")
private val SLEEP_FADE = booleanPreferencesKey("sleep_timer_fade")
private val EQ_PRESET_NAMES = stringPreferencesKey("equalizer_preset_names")
private val EQ_BAND_COUNT = intPreferencesKey("equalizer_band_count")
private val EQ_LEVEL_MIN = intPreferencesKey("equalizer_level_min")
private val EQ_LEVEL_MAX = intPreferencesKey("equalizer_level_max")

private fun encodeCursors(cursors: Map<Long, Long>): String =
    cursors.entries.sortedBy { it.key }.joinToString(",") { "${it.key}=${it.value}" }

private fun decodeCursors(raw: String?): Map<Long, Long> {
    if (raw.isNullOrBlank()) return emptyMap()
    val out = mutableMapOf<Long, Long>()
    raw.split(',').forEach { part ->
        val bits = part.split('=')
        if (bits.size != 2) return@forEach
        val chat = bits[0].toLongOrNull() ?: return@forEach
        val message = bits[1].toLongOrNull() ?: return@forEach
        out[chat] = message
    }
    return out
}

private fun ThemeMode.storageKey(): String = when (this) {
    ThemeMode.System -> "system"
    ThemeMode.Light -> "light"
    ThemeMode.Dark -> "dark"
    ThemeMode.Amoled -> "amoled"
}

private fun themeModeOf(value: String?): ThemeMode = when (value) {
    "system" -> ThemeMode.System
    "light" -> ThemeMode.Light
    "dark" -> ThemeMode.Dark
    "amoled" -> ThemeMode.Amoled
    else -> ThemeMode.Dark
}

private fun Preferences.toAudioSettings(): AudioSettings = AudioSettings(
    replayGain = replayGainModeOf(this[RG_MODE]),
    preampDb = (this[RG_PREAMP] ?: 0) / 100f,
    preventClipping = this[RG_CLIP] ?: true,
    normalizeUntagged = this[NORMALIZE_UNTAGGED] ?: true,
    equalizerEnabled = this[EQ_ENABLED] ?: false,
    equalizerPreset = this[EQ_PRESET] ?: 0,
    equalizerBands = decodeBands(this[EQ_BANDS]),
    skipSilence = this[SKIP_SILENCE] ?: false,
    speed = (this[SPEED] ?: 1_000) / 1_000f,
    pitch = (this[PITCH] ?: 1_000) / 1_000f,
    crossfadeSeconds = (this[CROSSFADE] ?: 0).coerceIn(0, 12),
)

private fun Preferences.toEqualizerCatalog(): EqualizerCatalog = EqualizerCatalog(
    presets = decodePresets(this[EQ_PRESET_NAMES]),
    bandCount = this[EQ_BAND_COUNT] ?: 0,
    levelMin = this[EQ_LEVEL_MIN] ?: -1_500,
    levelMax = this[EQ_LEVEL_MAX] ?: 1_500,
)

private fun Preferences.toSleepTimer(): SleepTimerPreference = SleepTimerPreference(
    minutes = this[SLEEP_MINUTES] ?: 30,
    endOfTrack = this[SLEEP_END] ?: false,
    fade = this[SLEEP_FADE] ?: false,
).normalized()

private fun Preferences.toLibraryScan(): LibraryScanFilter = LibraryScanFilter(
    minDuration = minTrackDurationOf(this[MIN_DURATION]),
    includeFolders = this[INCLUDE_FOLDERS].orEmpty(),
    excludeFolders = this[EXCLUDE_FOLDERS].orEmpty(),
)

private fun animationIntensityOf(value: Float?): Float = NavaAnimationIntensity.nearest(value ?: NavaAnimationIntensity.DEFAULT)

private fun Preferences.designStyle(): NavaDesignStyle {
    val stored = this[THEME_STYLE]
    if (stored != null) return NavaDesignStyle.fromId(stored)
    return if (this[THEME_SOURCE] == "dynamic") NavaDesignStyle.Material3 else NavaDesignStyle.ImmersiveAudio
}

private fun Preferences.accentOverride(): Int? {
    if (this[ACCENT_ON] == false) return null
    if (this[ACCENT_ON] == true) return this[THEME_ACCENT]
    if (this[THEME_STYLE] == null && this[THEME_SOURCE] == "accent") return this[THEME_ACCENT]
    return null
}

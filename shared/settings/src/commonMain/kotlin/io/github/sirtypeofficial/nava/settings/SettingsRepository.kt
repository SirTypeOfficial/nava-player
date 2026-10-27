// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.sirtypeofficial.nava.designsystem.ThemeAccentSwatches
import io.github.sirtypeofficial.nava.designsystem.ThemeMode
import io.github.sirtypeofficial.nava.designsystem.ThemePreset
import io.github.sirtypeofficial.nava.designsystem.ThemeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface SettingsRepository {
    val hideDuplicates: Flow<Boolean>
    suspend fun setHideDuplicates(enabled: Boolean)

    val themeMode: Flow<ThemeMode>
    suspend fun setThemeMode(mode: ThemeMode)

    val amoled: Flow<Boolean>
    suspend fun setAmoled(enabled: Boolean)

    val themeSource: Flow<ThemeSource>
    val themePresetId: Flow<String>
    suspend fun setThemeSource(source: ThemeSource)

    val artworkColors: Flow<Boolean>
    suspend fun setArtworkColors(enabled: Boolean)

    val crashReportsEnabled: Flow<Boolean>
    suspend fun setCrashReportsEnabled(enabled: Boolean)

    val nextUpRule: Flow<String>
    suspend fun setNextUpRule(value: String)

    val songSort: Flow<SongSort>
    suspend fun setSongSort(sort: SongSort)
}

enum class SongSortField { Title, Artist, Album, DateAdded, Duration, FileName }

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
    SongSortField.Duration -> "duration"
    SongSortField.FileName -> "file_name"
}

fun songSortFieldOf(value: String?): SongSortField = when (value) {
    "artist" -> SongSortField.Artist
    "album" -> SongSortField.Album
    "date_added" -> SongSortField.DateAdded
    "duration" -> SongSortField.Duration
    "file_name" -> SongSortField.FileName
    else -> SongSortField.Title
}

class DataStoreSettingsRepository(
    private val store: DataStore<Preferences>,
) : SettingsRepository {
    override val hideDuplicates: Flow<Boolean> = store.data.map { prefs -> prefs[HIDE_DUPLICATES] ?: false }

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

    override val themeSource: Flow<ThemeSource> = store.data.map { prefs -> prefs.toThemeSource() }

    override val themePresetId: Flow<String> = store.data.map { prefs -> prefs[THEME_PRESET] ?: ThemePreset.Ink.id }

    override suspend fun setThemeSource(source: ThemeSource) {
        store.edit { prefs ->
            when (source) {
                ThemeSource.Dynamic -> prefs[THEME_SOURCE] = SOURCE_DYNAMIC
                is ThemeSource.Preset -> {
                    prefs[THEME_SOURCE] = SOURCE_PRESET
                    prefs[THEME_PRESET] = source.id
                }
                is ThemeSource.Accent -> {
                    prefs[THEME_SOURCE] = SOURCE_ACCENT
                    prefs[THEME_ACCENT] = source.argb
                }
            }
        }
    }

    override val artworkColors: Flow<Boolean> = store.data.map { prefs -> prefs[ARTWORK_COLORS] ?: false }

    override suspend fun setArtworkColors(enabled: Boolean) {
        store.edit { prefs -> prefs[ARTWORK_COLORS] = enabled }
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

    override val songSort: Flow<SongSort> = store.data.map { prefs ->
        SongSort(songSortFieldOf(prefs[SONG_SORT]), prefs[SONG_SORT_DESC] ?: false)
    }

    override suspend fun setSongSort(sort: SongSort) {
        store.edit { prefs ->
            prefs[SONG_SORT] = sort.field.storageKey()
            prefs[SONG_SORT_DESC] = sort.descending
        }
    }

    private companion object {
        const val SOURCE_PRESET = "preset"
        const val SOURCE_DYNAMIC = "dynamic"
        const val SOURCE_ACCENT = "accent"
    }
}

private val HIDE_DUPLICATES = booleanPreferencesKey("hide_duplicates")
private val THEME_MODE = stringPreferencesKey("theme_mode")
private val AMOLED = booleanPreferencesKey("amoled")
private val THEME_SOURCE = stringPreferencesKey("theme_source")
private val THEME_PRESET = stringPreferencesKey("theme_preset")
private val THEME_ACCENT = intPreferencesKey("theme_accent")
private val ARTWORK_COLORS = booleanPreferencesKey("artwork_colors")
private val CRASH_REPORTS = booleanPreferencesKey("crash_reports_enabled")
private val NEXT_UP = stringPreferencesKey("next_up_rule")
private val SONG_SORT = stringPreferencesKey("song_sort")
private val SONG_SORT_DESC = booleanPreferencesKey("song_sort_desc")

private fun ThemeMode.storageKey(): String = when (this) {
    ThemeMode.System -> "system"
    ThemeMode.Light -> "light"
    ThemeMode.Dark -> "dark"
}

private fun themeModeOf(value: String?): ThemeMode = when (value) {
    "light" -> ThemeMode.Light
    "dark" -> ThemeMode.Dark
    else -> ThemeMode.System
}

private fun Preferences.toThemeSource(): ThemeSource {
    val preset = this[THEME_PRESET] ?: ThemePreset.Ink.id
    return when (this[THEME_SOURCE]) {
        "dynamic" -> ThemeSource.Dynamic
        "accent" -> ThemeSource.Accent(this[THEME_ACCENT] ?: ThemeAccentSwatches.first())
        else -> ThemeSource.Preset(preset)
    }
}

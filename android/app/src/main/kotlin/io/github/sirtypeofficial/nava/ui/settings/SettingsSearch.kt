// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package io.github.sirtypeofficial.nava.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.sirtypeofficial.nava.ENABLE_TELEGRAM_SIGN_IN
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.NavaSpacing
import io.github.sirtypeofficial.nava.model.TextFold
import io.github.sirtypeofficial.nava.ui.components.reducedMotion
import kotlinx.coroutines.delay

class SettingsAnchorState {
    var highlight by mutableStateOf<String?>(null)
}

val LocalSettingsAnchor = staticCompositionLocalOf { SettingsAnchorState() }

sealed interface SettingsSearchTarget {
    data class Screen(val destination: SettingsDestination) : SettingsSearchTarget
    data object Telegram : SettingsSearchTarget
}

data class SettingsSearchEntry(
    val id: String,
    val target: SettingsSearchTarget,
    @param:StringRes val title: Int,
    val titleEn: String,
    val titleFa: String,
    val keywordsEn: String,
    val keywordsFa: String,
) {
    val folded: String = TextFold.fold("$titleEn $titleFa $keywordsEn $keywordsFa")
}

fun settingsSearchHits(
    query: String,
    index: List<SettingsSearchEntry> = SettingsCatalog,
): List<SettingsSearchEntry> {
    val tokens = TextFold.fold(query).split(' ').filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return emptyList()
    return index.filter { entry ->
        // The Telegram account row opens TDLib sign-in. Parked for 0.8.1+. Do not delete the catalog entry.
        if (!ENABLE_TELEGRAM_SIGN_IN && entry.target is SettingsSearchTarget.Telegram) return@filter false
        tokens.all { entry.folded.contains(it) }
    }
}

@Composable
internal fun Modifier.settingsAnchor(id: String): Modifier {
    val state = LocalSettingsAnchor.current
    val requester = remember(id) { BringIntoViewRequester() }
    val highlighted = state.highlight == id
    val reduced = reducedMotion()
    LaunchedEffect(highlighted) {
        if (!highlighted) return@LaunchedEffect
        requester.bringIntoView()
        delay(if (reduced) 0L else 1_200L)
        if (state.highlight == id) state.highlight = null
    }
    val tint = if (highlighted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    } else {
        Color.Transparent
    }
    return this
        .bringIntoViewRequester(requester)
        .background(tint)
}

@Composable
internal fun SettingsSearchField(
    query: String,
    onQuery: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.settings_search)
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = NavaSpacing.touch)
            .testTag("settings-search"),
        singleLine = true,
        label = { Text(label) },
        textStyle = MaterialTheme.typography.bodyLarge,
    )
}

private fun screen(
    id: String,
    destination: SettingsDestination,
    @StringRes title: Int,
    en: String,
    fa: String,
    keywordsEn: String,
    keywordsFa: String,
) = SettingsSearchEntry(id, SettingsSearchTarget.Screen(destination), title, en, fa, keywordsEn, keywordsFa)

internal val SettingsCatalog: List<SettingsSearchEntry> = listOf(
    screen("next_up", SettingsDestination.Playback, R.string.settings_next_up, "Next up", "آهنگ بعدی", "playback queue autoplay", "پخش صف"),
    screen("lyrics_source", SettingsDestination.Playback, R.string.settings_lyrics_source, "Lyrics source", "منبع متن ترانه", "offline lrclib online", "آفلاین متن ترانه"),
    screen("pause_noisy", SettingsDestination.Playback, R.string.settings_pause_noisy, "Pause when unplugged", "مکث با جدا شدن هدفون", "headphones noisy", "هدفون مکث"),
    screen("swipe_end", SettingsDestination.Playback, R.string.settings_swipe_toward_end, "Swipe toward the end", "کشیدن به سمت پایان", "swipe like favourite favorite", "کشیدن پسند\u06CCدن"),
    screen("swipe_start", SettingsDestination.Playback, R.string.settings_swipe_toward_start, "Swipe toward the start", "کشیدن به سمت آغاز", "swipe queue play next hide", "کشیدن صف پنهان"),
    screen("replay_gain", SettingsDestination.Playback, R.string.settings_replay_gain, "ReplayGain", "ReplayGain", "loudness track album", "بلندی آلبوم"),
    screen("normalize", SettingsDestination.Playback, R.string.settings_normalize_untagged, "Normalize untagged tracks", "نرمال\u200cسازی قطعه\u200cهای بدون برچسب", "loudness", "بلندی"),
    screen("preamp", SettingsDestination.Playback, R.string.settings_preamp, "Preamp", "پیش\u200cتقویت", "volume gain", "صدا"),
    screen("clipping", SettingsDestination.Playback, R.string.settings_prevent_clipping, "Prevent clipping", "جلوگیری از برش صدا", "peak", "قله"),
    screen("equalizer", SettingsDestination.Playback, R.string.settings_equalizer, "Equalizer", "اکولایزر", "eq bands", "باند"),
    screen("skip_silence", SettingsDestination.Playback, R.string.settings_skip_silence, "Skip silence", "رد شدن از سکوت", "gap", "سکوت"),
    screen("speed", SettingsDestination.Playback, R.string.settings_speed, "Playback speed", "سرعت پخش", "tempo", "سرعت"),
    screen("pitch", SettingsDestination.Playback, R.string.settings_pitch, "Pitch", "زیروبمی", "pitch", "زیروبمی"),
    screen("crossfade", SettingsDestination.Playback, R.string.settings_crossfade, "Crossfade", "محو بین قطعه\u200cها", "fade mix", "محو"),
    screen("hide_duplicates", SettingsDestination.Library, R.string.settings_hide_duplicates, "Hide duplicates", "پنهان کردن تکراری\u200cها", "library duplicates", "کتابخانه تکراری"),
    screen("min_duration", SettingsDestination.Library, R.string.settings_min_duration, "Minimum track length", "کمترین مدت قطعه", "duration skip short", "مدت"),
    screen("rescan", SettingsDestination.Library, R.string.library_rescan, "Rescan library", "بررسی دوبارهٔ کتابخانه", "scan", "بررسی"),
    screen("scan_report", SettingsDestination.Library, R.string.settings_scan_report, "Scan report", "گزارش بررسی", "scan", "گزارش"),
    screen("music_folders", SettingsDestination.Library, R.string.settings_music_folders, "Music folders", "پوشه\u200cهای موسیقی", "folders include exclude", "پوشه"),
    screen("add_folder", SettingsDestination.Folders, R.string.settings_add_folder, "Add folder", "افزودن پوشه", "saf folder", "پوشه"),
    screen("hidden_items", SettingsDestination.Folders, R.string.hidden_items_title, "Hidden items", "موارد پنهان", "unhide hidden", "پنهان"),
    screen("theme_mode", SettingsDestination.Appearance, R.string.settings_theme_mode, "Mode", "حالت", "theme appearance light dark system", "پوسته ظاهر روشن تاریک زمینه"),
    screen("amoled", SettingsDestination.Appearance, R.string.settings_amoled, "Black background", "زمینه سیاه", "amoled oled black", "سیاه"),
    screen("presets", SettingsDestination.Appearance, R.string.settings_style, "Style", "سبک", "theme style palette", "سبک پالت"),
    screen("accent", SettingsDestination.Appearance, R.string.settings_accent, "Accent", "رنگ تأکید", "color", "رنگ"),
    screen("dynamic", SettingsDestination.Appearance, R.string.style_material3, "Material 3", "متریال ۳", "dynamic material you device colors", "دستگاه متریال"),
    screen("density", SettingsDestination.Appearance, R.string.settings_density, "Density", "تراکم", "compact comfortable spacious", "تراکم"),
    screen("animation", SettingsDestination.Appearance, R.string.settings_animation, "Animation", "حرکت", "animation intensity", "حرکت شدت"),
    screen("artwork_colors", SettingsDestination.Appearance, R.string.settings_artwork_colors, "Colors from artwork", "رنگ از جلد آلبوم", "cover gradient", "جلد"),
    screen("artwork_blur", SettingsDestination.Appearance, R.string.settings_artwork_blur, "Artwork blur", "تاری جلد", "blur strength", "تاری شدت"),
    screen("corner", SettingsDestination.Appearance, R.string.settings_corner_radius, "Corner radius", "گردی گوشه\u200cها", "compact rounded", "گوشه گرد"),
    screen("glass", SettingsDestination.Appearance, R.string.settings_glass, "Glass intensity", "شدت شیشه", "blur glass", "شیشه"),
    screen("reduce_motion", SettingsDestination.Appearance, R.string.settings_reduce_motion, "Reduce motion", "کاهش حرکت", "animation", "حرکت"),
    screen("sources_saved", SettingsDestination.Sources, R.string.sources_saved_title, "Telegram saved music", "موسیقی ذخیره\u200cشده تلگرام", "sources download", "منبع دانلود"),
    screen("sources_media", SettingsDestination.Sources, R.string.sources_media_title, "Other Telegram apps", "سایر برنامه\u200cهای تلگرام", "android media", "برنامه"),
    screen("sources_shizuku", SettingsDestination.Sources, R.string.sources_shizuku_title, "Telegram downloads (via Shizuku)", "دانلودهای تلگرام (با شیزوکو)", "shizuku", "شیزوکو"),
    screen("crash_reports", SettingsDestination.Privacy, R.string.settings_crash_reports, "Send crash reports", "ارسال گزارش خرابی", "privacy crash", "حریم خرابی"),
    screen("clear_search", SettingsDestination.Privacy, R.string.settings_clear_search, "Clear search history", "پاک کردن تاریخچه جستجو", "privacy search", "جستجو"),
    screen("clear_plays", SettingsDestination.Privacy, R.string.settings_clear_plays, "Clear play history", "پاک کردن تاریخچه پخش", "privacy stats", "تاریخچه"),
    screen("privacy_policy", SettingsDestination.Privacy, R.string.settings_privacy_policy, "Privacy policy", "سیاست حریم خصوصی", "policy", "سیاست"),
    screen("about_version", SettingsDestination.About, R.string.settings_about, "About", "درباره", "version licence license credit", "نسخه پروانه"),
    screen("about_source", SettingsDestination.About, R.string.settings_source, "Source code", "کد منبع", "github", "منبع"),
    screen("about_oss", SettingsDestination.About, R.string.settings_oss, "Open-source licences", "پروانه\u200cهای متن\u200cباز", "licence license", "پروانه"),
    SettingsSearchEntry(
        id = "telegram",
        target = SettingsSearchTarget.Telegram,
        title = R.string.settings_telegram,
        titleEn = "Telegram",
        titleFa = "تلگرام",
        keywordsEn = "sign in login account",
        keywordsFa = "ورود حساب",
    ),
)

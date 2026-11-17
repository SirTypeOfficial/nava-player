// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.player

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.palette.graphics.Palette
import coil3.BitmapImage
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.request.crossfade
import io.github.sirtypeofficial.nava.designsystem.LocalNavaMotion
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.designsystem.tintKeepingContrast
import io.github.sirtypeofficial.nava.designsystem.ThemeMode
import io.github.sirtypeofficial.nava.designsystem.ThemeSettings
import io.github.sirtypeofficial.nava.designsystem.ThemeSource
import io.github.sirtypeofficial.nava.designsystem.buildColorScheme
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

private const val ACCENT_SAMPLE_PX = 128

internal val LocalArtworkAccent = staticCompositionLocalOf<Color?> { null }

internal fun pickArtworkAccent(vibrant: Int?, dominant: Int?, muted: Int?): Int? =
    ArtworkPalette.pick(vibrant, dominant, muted)

/** Opaque mini-player fill. No artwork colour keeps [surface]. */
internal fun miniPlayerFill(surface: Color, accent: Color?, text: Color): Color {
    if (accent == null) return surface
    return tintKeepingContrast(surface, accent, text, 0.55f)
}

internal fun artworkAccentKey(albumId: Long?): Long? = albumId?.takeIf { it != 0L }

@Composable
internal fun ArtworkColorTheme(
    albumId: Long?,
    content: @Composable () -> Unit,
) {
    val settings = remember {
        GlobalContext.get().get<SettingsRepository>()
    }
    val artworkColors by settings.artworkColors.collectAsStateWithLifecycle(true)
    val mode by settings.themeMode.collectAsStateWithLifecycle(ThemeMode.Dark)
    val amoled by settings.amoled.collectAsStateWithLifecycle(false)
    val rawAccent = rememberArtworkAccent(albumId)
    val themeAccent = if (artworkColors) rawAccent else null
    val reduced = LocalNavaMotion.current.reduceMotion
    val dark = when (mode) {
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
        ThemeMode.System -> isSystemInDarkTheme()
    }
    val scheme = if (themeAccent == null) {
        MaterialTheme.colorScheme
    } else {
        buildColorScheme(ThemeSource.Accent(themeAccent), dark = dark, amoled = amoled)
    }
    val shown = if (artworkColors) rawAccent?.let { Color(it) } else null
    NavaTheme(
        settings = ThemeSettings(
            mode = if (dark) ThemeMode.Dark else ThemeMode.Light,
            amoled = false,
            source = ThemeSource.Dynamic,
            reduceMotion = reduced,
        ),
        dynamicScheme = scheme,
    ) {
        CompositionLocalProvider(LocalArtworkAccent provides shown) {
            content()
        }
    }
}

@Composable
internal fun rememberArtworkColorsEnabled(): Boolean {
    val settings = remember { GlobalContext.get().get<SettingsRepository>() }
    val enabled by settings.artworkColors.collectAsStateWithLifecycle(true)
    return enabled
}

@Composable
internal fun rememberArtworkBlur(): Float {
    val settings = remember { GlobalContext.get().get<SettingsRepository>() }
    val blur by settings.artworkBlur.collectAsStateWithLifecycle(0.6f)
    return blur.coerceIn(0f, 1f)
}

@Composable
internal fun rememberMiniPlayerAccent(albumId: Long?): Color? {
    val enabled = rememberArtworkColorsEnabled()
    val raw = rememberArtworkAccent(albumId)
    return if (enabled) raw?.let { Color(it) } else null
}

@Composable
internal fun rememberArtworkAccent(albumId: Long?): Int? {
    val context = LocalContext.current
    val key = ArtworkPalette.key(albumId)
    var accent by remember(key) {
        mutableStateOf(key?.let(artworkPaletteCache::get))
    }
    LaunchedEffect(key) {
        accent = key?.let(artworkPaletteCache::get)
        if (key == null || accent != null) return@LaunchedEffect
        val id = albumId ?: return@LaunchedEffect
        accent = loadArtworkAccent(context.applicationContext, id)
    }
    return accent
}

private suspend fun loadArtworkAccent(context: Context, albumId: Long): Int? {
    val key = ArtworkPalette.key(albumId) ?: return null
    artworkPaletteCache.get(key)?.let { return it }
    return try {
        val uri = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)
        val request = ImageRequest.Builder(context)
            .data(uri)
            .size(ACCENT_SAMPLE_PX)
            .allowHardware(false)
            .crossfade(false)
            .build()
        val result = SingletonImageLoader.get(context).execute(request)
        val success = result as? SuccessResult ?: return null
        val bitmap = (success.image as? BitmapImage)?.bitmap ?: return null
        val accent = withContext(Dispatchers.Default) {
            val palette = Palette.Builder(bitmap).resizeBitmapArea(64 * 64).generate()
            ArtworkPalette.pick(
                palette.vibrantSwatch?.rgb,
                palette.dominantSwatch?.rgb,
                palette.mutedSwatch?.rgb,
            )
        }
        if (accent != null) artworkPaletteCache.put(key, accent)
        accent
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }
}

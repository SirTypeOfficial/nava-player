// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.view.KeyEvent
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.github.sirtypeofficial.nava.MainActivity
import io.github.sirtypeofficial.nava.R
import io.github.sirtypeofficial.nava.designsystem.ThemePreset
import io.github.sirtypeofficial.nava.designsystem.ThemeSettings
import io.github.sirtypeofficial.nava.designsystem.ThemeSource
import io.github.sirtypeofficial.nava.designsystem.buildColorScheme
import io.github.sirtypeofficial.nava.designsystem.resolveTheme
import io.github.sirtypeofficial.nava.designsystem.widgetPalette
import io.github.sirtypeofficial.nava.player.platform.EXTRA_OPEN_NOW_PLAYING
import io.github.sirtypeofficial.nava.player.platform.WidgetState
import io.github.sirtypeofficial.nava.player.platform.requestNowPlayingWidgetRefresh
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.ui.library.creditLabel
import kotlinx.coroutines.flow.first
import org.koin.core.context.GlobalContext

internal object WidgetPrefs {
    val title = stringPreferencesKey("title")
    val artist = stringPreferencesKey("artist")
    val playing = booleanPreferencesKey("playing")
    val hasMedia = booleanPreferencesKey("has_media")
    val artwork = stringPreferencesKey("artwork")
}

class NavaNowPlayingWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(110.dp, 40.dp),
            DpSize(250.dp, 40.dp),
            DpSize(250.dp, 110.dp),
        ),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val stored = getAppWidgetState(context, PreferencesGlanceStateDefinition, id).toWidgetState()
        val artwork = decodeWidgetArtwork(context, stored.artworkKey)
        val theme = readWidgetTheme(context)
        provideContent {
            GlanceTheme(colors = ColorProviders(theme.light, theme.dark)) {
                NowPlayingWidgetContent(
                    state = stored,
                    artwork = artwork,
                    corner = theme.corner,
                )
            }
        }
    }
}

class NavaNowPlayingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NavaNowPlayingWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        context.requestNowPlayingWidgetRefresh()
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        context.requestNowPlayingWidgetRefresh()
    }
}

@Composable
private fun NowPlayingWidgetContent(state: WidgetState, artwork: Bitmap?, corner: Dp) {
    val context = LocalContext.current
    val nothing = context.getString(R.string.widget_nothing_playing)
    val playCd = context.getString(R.string.action_play)
    val pauseCd = context.getString(R.string.action_pause)
    val previousCd = context.getString(R.string.action_previous)
    val nextCd = context.getString(R.string.action_next)
    val artCd = context.getString(R.string.cd_artwork)
    val open = openNowPlaying()
    val playPause = transport(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    val previous = transport(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    val next = transport(KeyEvent.KEYCODE_MEDIA_NEXT)
    val size = LocalSize.current
    val wide = size.width >= 180.dp
    val tall = size.height >= 80.dp
    GlanceTheme {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.surface)
                .cornerRadius(corner)
                .clickable(open)
                .padding(all = if (tall) 10.dp else 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (!state.hasMedia) {
                EmptyRow(nothing, playCd, playPause, wide)
            } else if (!wide) {
                SmallRow(artwork, artCd, state.isPlaying, playCd, pauseCd, playPause)
            } else {
                MediumRow(
                    state = state,
                    artwork = artwork,
                    artCd = artCd,
                    playCd = playCd,
                    pauseCd = pauseCd,
                    previousCd = previousCd,
                    nextCd = nextCd,
                    onPlayPause = playPause,
                    onPrevious = previous,
                    onNext = next,
                    compact = !tall,
                )
            }
        }
    }
}

@Composable
private fun EmptyRow(nothing: String, playCd: String, onPlay: Action, wide: Boolean) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Note(if (wide) 40.dp else 28.dp, nothing)
        Text(
            text = nothing,
            modifier = GlanceModifier.defaultWeight().padding(horizontal = 8.dp),
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = if (wide) 14.sp else 12.sp),
            maxLines = 1,
        )
        TransportIcon(R.drawable.ic_widget_play, playCd, onPlay, if (wide) 36.dp else 28.dp)
    }
}

@Composable
private fun SmallRow(
    artwork: Bitmap?,
    artCd: String,
    isPlaying: Boolean,
    playCd: String,
    pauseCd: String,
    onPlayPause: Action,
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(artwork, artCd, 32.dp)
        Spacer(modifier = GlanceModifier.defaultWeight())
        PlayPause(isPlaying, playCd, pauseCd, onPlayPause, 32.dp)
    }
}

@Composable
private fun MediumRow(
    state: WidgetState,
    artwork: Bitmap?,
    artCd: String,
    playCd: String,
    pauseCd: String,
    previousCd: String,
    nextCd: String,
    onPlayPause: Action,
    onPrevious: Action,
    onNext: Action,
    compact: Boolean,
) {
    val art = if (compact) 32.dp else 72.dp
    val icon = if (compact) 28.dp else 36.dp
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(artwork, artCd, art)
        Column(modifier = GlanceModifier.defaultWeight().padding(horizontal = 8.dp)) {
            Text(
                text = state.title,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = if (compact) 13.sp else 16.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
            if (state.artist.isNotEmpty()) {
                Text(
                    text = creditLabel(
                        state.artist,
                        LocalContext.current.getString(R.string.credits_unknown),
                        state.artist,
                    ),
                    style = TextStyle(
                        color = GlanceTheme.colors.secondary,
                        fontSize = if (compact) 11.sp else 13.sp,
                    ),
                    maxLines = 1,
                )
            }
        }
        TransportIcon(R.drawable.ic_widget_previous, previousCd, onPrevious, icon)
        Spacer(modifier = GlanceModifier.width(4.dp))
        PlayPause(state.isPlaying, playCd, pauseCd, onPlayPause, icon)
        Spacer(modifier = GlanceModifier.width(4.dp))
        TransportIcon(R.drawable.ic_widget_next, nextCd, onNext, icon)
    }
}

@Composable
private fun Artwork(bitmap: Bitmap?, artCd: String, edge: androidx.compose.ui.unit.Dp) {
    val modifier = GlanceModifier.size(edge).cornerRadius(8.dp)
    if (bitmap != null) {
        Image(
            provider = ImageProvider(bitmap),
            contentDescription = artCd,
            modifier = modifier,
            contentScale = ContentScale.Crop,
        )
    } else {
        Note(edge, artCd)
    }
}

@Composable
private fun Note(edge: androidx.compose.ui.unit.Dp, description: String) {
    Image(
        provider = ImageProvider(R.drawable.ic_widget_note),
        contentDescription = description,
        modifier = GlanceModifier.size(edge).cornerRadius(8.dp),
        colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurface),
    )
}

@Composable
private fun PlayPause(
    isPlaying: Boolean,
    playCd: String,
    pauseCd: String,
    onClick: Action,
    edge: androidx.compose.ui.unit.Dp,
) {
    TransportIcon(
        icon = if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
        description = if (isPlaying) pauseCd else playCd,
        onClick = onClick,
        edge = edge,
    )
}

@Composable
private fun TransportIcon(icon: Int, description: String, onClick: Action, edge: androidx.compose.ui.unit.Dp) {
    Image(
        provider = ImageProvider(icon),
        contentDescription = description,
        modifier = GlanceModifier.size(edge).clickable(onClick),
        colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
    )
}

@Composable
private fun openNowPlaying(): Action {
    val context = LocalContext.current
    return actionStartActivity(
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_NOW_PLAYING, true)
        },
    )
}

@Composable
private fun transport(keyCode: Int): Action =
    actionRunCallback<WidgetTransportAction>(
        actionParametersOf(WidgetTransportAction.KeyCode to keyCode),
    )

private fun Preferences.toWidgetState(): WidgetState = WidgetState(
    title = this[WidgetPrefs.title].orEmpty(),
    artist = this[WidgetPrefs.artist].orEmpty(),
    isPlaying = this[WidgetPrefs.playing] == true,
    hasMedia = this[WidgetPrefs.hasMedia] == true,
    artworkKey = this[WidgetPrefs.artwork]?.takeIf { it.isNotEmpty() },
)

private data class WidgetTheme(val light: ColorScheme, val dark: ColorScheme, val corner: Dp)

private suspend fun readWidgetTheme(context: Context): WidgetTheme {
    val repo = runCatching { GlobalContext.get().get<SettingsRepository>() }.getOrNull()
    val settings = if (repo == null) {
        ThemeSettings()
    } else {
        ThemeSettings(
            mode = repo.themeMode.first(),
            amoled = repo.amoled.first(),
            source = repo.themeSource.first(),
            cornerScale = repo.cornerScale.first(),
            glassIntensity = repo.glassIntensity.first(),
        )
    }
    val preset = repo?.themePresetId?.first() ?: ThemePreset.Nava.id
    val available = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val light = resolveTheme(settings, available, systemInDarkTheme = false, rememberedPresetId = preset)
    val dark = resolveTheme(settings, available, systemInDarkTheme = true, rememberedPresetId = preset)
    val lightDynamic = if (light.source is ThemeSource.Dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicLightColorScheme(context)
    } else {
        null
    }
    val darkDynamic = if (dark.source is ThemeSource.Dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context)
    } else {
        null
    }
    val lightScheme = buildColorScheme(light.source, light.dark, light.amoled, lightDynamic)
    val darkScheme = buildColorScheme(dark.source, dark.dark, dark.amoled, darkDynamic)
    return WidgetTheme(
        light = lightScheme,
        dark = darkScheme,
        corner = widgetPalette(darkScheme, settings.cornerScale).cornerDp.dp,
    )
}

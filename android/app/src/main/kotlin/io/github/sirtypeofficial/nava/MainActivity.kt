// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sirtypeofficial.nava.database.NavaDatabase
import io.github.sirtypeofficial.nava.designsystem.NavaAnimationIntensity
import io.github.sirtypeofficial.nava.designsystem.navaMotion
import io.github.sirtypeofficial.nava.designsystem.NavaCornerScale
import io.github.sirtypeofficial.nava.designsystem.NavaDensity
import io.github.sirtypeofficial.nava.designsystem.NavaDesignStyle
import io.github.sirtypeofficial.nava.designsystem.NavaGlassIntensity
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.designsystem.ResolvedTheme
import io.github.sirtypeofficial.nava.designsystem.ThemeMode
import io.github.sirtypeofficial.nava.designsystem.ThemeSettings
import io.github.sirtypeofficial.nava.designsystem.resolveTheme
import androidx.lifecycle.lifecycleScope
import io.github.sirtypeofficial.nava.library.PlaybackCatalog
import io.github.sirtypeofficial.nava.library.parsePlaybackLink
import io.github.sirtypeofficial.nava.library.resolvePlaybackLink
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import io.github.sirtypeofficial.nava.player.platform.EXTRA_OPEN_NOW_PLAYING
import io.github.sirtypeofficial.nava.player.platform.NOW_PLAYING_LINK
import io.github.sirtypeofficial.nava.player.platform.isOpenNowPlayingIntent
import io.github.sirtypeofficial.nava.player.platform.requestNowPlayingWidgetRefresh
import io.github.sirtypeofficial.nava.shortcuts.ShortcutLaunch
import io.github.sirtypeofficial.nava.settings.ReduceMotionMode
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.resolveReduceMotion
import io.github.sirtypeofficial.nava.ui.components.animatorDurationScale
import io.github.sirtypeofficial.nava.ui.NavaApp
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

class MainActivity : ComponentActivity() {
    private var openNowPlayingRequest by mutableIntStateOf(0)
    private var shortcutSerial = 0
    private var shortcutLaunch by mutableStateOf<ShortcutLaunch?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        val motion = navaMotion()
        val removeAnimations = runCatching {
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
        val fadeMs = motion.durationMs(motion.shortMs).toLong()
        splash.setOnExitAnimationListener { screen ->
            if (removeAnimations || fadeMs == 0L) {
                screen.remove()
            } else {
                screen.view.animate().alpha(0f).setDuration(fadeMs).withEndAction { screen.remove() }.start()
            }
        }
        if (savedInstanceState == null) {
            noteOpenNowPlaying(intent)
            noteShortcut(intent)
        }
        enableEdgeToEdge()
        val koin = GlobalContext.get()
        val settingsRepository = koin.get<SettingsRepository>()
        val io = koin.get<NavaDispatchers>().io
        setContent {
            val databaseReady by produceState(false) {
                withContext(io) { koin.get<NavaDatabase>() }
                value = true
            }
            val mode by settingsRepository.themeMode.collectAsStateWithLifecycle(ThemeMode.Dark)
            val amoled by settingsRepository.amoled.collectAsStateWithLifecycle(false)
            val style by settingsRepository.designStyle.collectAsStateWithLifecycle(NavaDesignStyle.ImmersiveAudio)
            val accent by settingsRepository.accentOverride.collectAsStateWithLifecycle(null)
            val corner by settingsRepository.cornerScale.collectAsStateWithLifecycle(NavaCornerScale.DEFAULT)
            val density by settingsRepository.density.collectAsStateWithLifecycle(NavaDensity.Comfortable)
            val intensity by settingsRepository.animationIntensity.collectAsStateWithLifecycle(
                NavaAnimationIntensity.DEFAULT,
            )
            val glass by settingsRepository.glassIntensity.collectAsStateWithLifecycle(NavaGlassIntensity.DEFAULT)
            val reduceMode by settingsRepository.reduceMotion.collectAsStateWithLifecycle(
                ReduceMotionMode.FollowSystem,
            )
            val animatorScale = animatorDurationScale(LocalContext.current.contentResolver)
            val context = LocalContext.current
            val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            val theme = ThemeSettings(
                mode = mode,
                amoled = amoled,
                style = style,
                accent = accent,
                cornerScale = corner,
                density = density,
                animationIntensity = intensity,
                glassIntensity = glass,
                reduceMotion = resolveReduceMotion(reduceMode, animatorScale),
            )
            val resolved = resolveTheme(
                settings = theme,
                dynamicColorAvailable = dynamicAvailable,
                systemInDarkTheme = isSystemInDarkTheme(),
            )
            LaunchedEffect(resolved, corner, density, intensity, glass, accent) {
                context.requestNowPlayingWidgetRefresh()
            }
            NavaTheme(
                settings = theme,
                dynamicScheme = dynamicSchemeFor(resolved, dynamicAvailable),
                dynamicColorAvailable = resolved.useDynamic,
            ) {
                if (databaseReady) {
                    NavaApp(
                        openNowPlayingRequest = openNowPlayingRequest,
                        shortcutLaunch = shortcutLaunch,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        noteOpenNowPlaying(intent)
        noteShortcut(intent)
    }

    private fun noteShortcut(intent: Intent) {
        val raw = intent.dataString ?: return
        if (!raw.startsWith("nava://")) return
        intent.data = null
        val serial = ++shortcutSerial
        val koin = GlobalContext.get()
        val io = koin.get<NavaDispatchers>().io
        lifecycleScope.launch {
            val target = withContext(io) {
                val parsed = parsePlaybackLink(raw) ?: return@withContext null
                resolvePlaybackLink(parsed, koin.get<PlaybackCatalog>().targets())
            } ?: return@launch
            shortcutLaunch = ShortcutLaunch(serial, target)
        }
    }

    private fun noteOpenNowPlaying(intent: Intent) {
        if (!isOpenNowPlayingIntent(intent)) return
        intent.removeExtra(EXTRA_OPEN_NOW_PLAYING)
        if (intent.dataString?.startsWith(NOW_PLAYING_LINK) == true) intent.data = null
        openNowPlayingRequest++
    }
}

@Composable
private fun dynamicSchemeFor(resolved: ResolvedTheme, available: Boolean) =
    if (resolved.useDynamic && available && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        platformDynamicScheme(LocalContext.current, resolved.dark)
    } else {
        null
    }

@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun platformDynamicScheme(context: android.content.Context, dark: Boolean) =
    if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

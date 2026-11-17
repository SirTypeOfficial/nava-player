// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sirtypeofficial.nava.database.NavaDatabase
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.designsystem.ThemeMode
import io.github.sirtypeofficial.nava.designsystem.ThemePreset
import io.github.sirtypeofficial.nava.designsystem.ThemeSettings
import io.github.sirtypeofficial.nava.designsystem.ThemeSource
import androidx.lifecycle.lifecycleScope
import io.github.sirtypeofficial.nava.library.PlaybackCatalog
import io.github.sirtypeofficial.nava.library.parsePlaybackLink
import io.github.sirtypeofficial.nava.library.resolvePlaybackLink
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import io.github.sirtypeofficial.nava.player.platform.EXTRA_OPEN_NOW_PLAYING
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
        super.onCreate(savedInstanceState)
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
            val source by settingsRepository.themeSource.collectAsStateWithLifecycle(
                ThemeSource.Preset(ThemePreset.Nava.id),
            )
            val reduceMode by settingsRepository.reduceMotion.collectAsStateWithLifecycle(
                ReduceMotionMode.FollowSystem,
            )
            val animatorScale = animatorDurationScale(LocalContext.current.contentResolver)
            val dark = when (mode) {
                ThemeMode.Dark -> true
                ThemeMode.Light -> false
                ThemeMode.System -> isSystemInDarkTheme()
            }
            NavaTheme(
                settings = ThemeSettings(
                    mode = mode,
                    amoled = amoled,
                    source = source,
                    reduceMotion = resolveReduceMotion(reduceMode, animatorScale),
                ),
                dynamicScheme = dynamicSchemeOrNull(source, dark),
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
        if (!intent.getBooleanExtra(EXTRA_OPEN_NOW_PLAYING, false)) return
        intent.removeExtra(EXTRA_OPEN_NOW_PLAYING)
        openNowPlayingRequest++
    }
}

@Composable
private fun dynamicSchemeOrNull(source: ThemeSource, dark: Boolean) =
    if (source is ThemeSource.Dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        platformDynamicScheme(LocalContext.current, dark)
    } else {
        null
    }

@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun platformDynamicScheme(context: android.content.Context, dark: Boolean) =
    if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

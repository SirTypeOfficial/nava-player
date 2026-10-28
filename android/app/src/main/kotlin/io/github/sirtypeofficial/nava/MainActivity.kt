// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava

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
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sirtypeofficial.nava.database.NavaDatabase
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.designsystem.ThemeMode
import io.github.sirtypeofficial.nava.designsystem.ThemePreset
import io.github.sirtypeofficial.nava.designsystem.ThemeSettings
import io.github.sirtypeofficial.nava.designsystem.ThemeSource
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.ui.NavaApp
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val koin = GlobalContext.get()
        val settingsRepository = koin.get<SettingsRepository>()
        val io = koin.get<NavaDispatchers>().io
        setContent {
            val databaseReady by produceState(false) {
                withContext(io) { koin.get<NavaDatabase>() }
                value = true
            }
            val mode by settingsRepository.themeMode.collectAsStateWithLifecycle(ThemeMode.System)
            val amoled by settingsRepository.amoled.collectAsStateWithLifecycle(false)
            val source by settingsRepository.themeSource.collectAsStateWithLifecycle(
                ThemeSource.Preset(ThemePreset.Ink.id),
            )
            val dark = when (mode) {
                ThemeMode.Dark -> true
                ThemeMode.Light -> false
                ThemeMode.System -> isSystemInDarkTheme()
            }
            NavaTheme(
                settings = ThemeSettings(mode = mode, amoled = amoled, source = source),
                dynamicScheme = dynamicSchemeOrNull(source, dark),
            ) {
                if (databaseReady) NavaApp()
            }
        }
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

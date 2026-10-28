// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.datastore.preferences.core.toMutablePreferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import io.github.sirtypeofficial.nava.player.platform.NowPlayingWidgetSink
import io.github.sirtypeofficial.nava.player.platform.WidgetState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.module.Module
import org.koin.dsl.module

fun widgetModule(context: Context): Module = module {
    single<NowPlayingWidgetSink> { GlanceNowPlayingWidgetSink(context) }
}

class GlanceNowPlayingWidgetSink(
    context: Context,
) : NowPlayingWidgetSink {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val component = ComponentName(appContext, NavaNowPlayingWidgetReceiver::class.java)

    override fun widgetsPlaced(): Boolean =
        AppWidgetManager.getInstance(appContext).getAppWidgetIds(component).isNotEmpty()

    override fun publish(state: WidgetState) {
        scope.launch {
            if (!widgetsPlaced()) return@launch
            val manager = GlanceAppWidgetManager(appContext)
            val ids = runCatching { manager.getGlanceIds(NavaNowPlayingWidget::class.java) }.getOrDefault(emptyList())
            if (ids.isEmpty()) return@launch
            val widget = NavaNowPlayingWidget()
            for (id in ids) {
                updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, id) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[WidgetPrefs.title] = state.title
                        this[WidgetPrefs.artist] = state.artist
                        this[WidgetPrefs.playing] = state.isPlaying
                        this[WidgetPrefs.hasMedia] = state.hasMedia
                        this[WidgetPrefs.artwork] = state.artworkKey.orEmpty()
                    }
                }
                widget.update(appContext, id)
            }
        }
    }
}

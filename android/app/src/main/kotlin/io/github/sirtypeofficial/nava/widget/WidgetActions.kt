// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.widget

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import io.github.sirtypeofficial.nava.player.platform.ACTION_WIDGET_RESUME
import io.github.sirtypeofficial.nava.player.platform.NavaPlaybackService
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

@androidx.annotation.OptIn(UnstableApi::class)
class WidgetTransportAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val keyCode = parameters[KeyCode] ?: KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        val appContext = context.applicationContext
        withContext(Dispatchers.Main.immediate) {
            val controller = connect(appContext)
            val handled = controller != null && controller.mediaItemCount > 0
            try {
                if (controller != null && handled) {
                    when (keyCode) {
                        KeyEvent.KEYCODE_MEDIA_NEXT -> controller.seekToNext()
                        KeyEvent.KEYCODE_MEDIA_PREVIOUS -> controller.seekToPrevious()
                        else -> if (controller.isPlaying) controller.pause() else controller.play()
                    }
                }
            } finally {
                controller?.release()
            }
            if (!handled && keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
                appContext.startForegroundService(
                    Intent(appContext, NavaPlaybackService::class.java).setAction(ACTION_WIDGET_RESUME),
                )
            }
        }
    }

    companion object {
        val KeyCode = ActionParameters.Key<Int>("nava_widget_key")
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
private suspend fun connect(context: Context): MediaController? {
    val future = MediaController.Builder(
        context,
        SessionToken(context, ComponentName(context, NavaPlaybackService::class.java)),
    ).buildAsync()
    val executor = Executor { command -> Handler(Looper.getMainLooper()).post(command) }
    return try {
        withTimeoutOrNull(3_000) {
            suspendCancellableCoroutine { cont ->
                future.addListener({
                    if (!cont.isActive) return@addListener
                    try {
                        cont.resume(future.get())
                    } catch (_: Exception) {
                        cont.resume(null)
                    }
                }, executor)
                cont.invokeOnCancellation { future.cancel(true) }
            }
        }
    } catch (_: Exception) {
        future.cancel(true)
        null
    }
}

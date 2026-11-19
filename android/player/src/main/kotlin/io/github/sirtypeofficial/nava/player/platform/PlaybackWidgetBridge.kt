// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.SystemClock
import androidx.media3.common.Player
import io.github.sirtypeofficial.nava.database.LibraryDao
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.player.ResumeCodec
import io.github.sirtypeofficial.nava.player.ResumeState
import io.github.sirtypeofficial.nava.player.platform.trackArtworkUri
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

fun Context.requestNowPlayingWidgetRefresh() {
    sendBroadcast(Intent(ACTION_WIDGET_REFRESH).setPackage(packageName))
}

/**
 * Publishes [WidgetState] from the playback service only. Returns before any
 * library read when the user has not placed a widget.
 */
class PlaybackWidgetBridge(
    private val service: Service,
    private val scope: CoroutineScope,
    private val player: () -> Player?,
) {
    private val mutex = Mutex()
    private var last: WidgetState? = null
    private var lastAtMs = 0L
    private var placeholderShown = false
    private var stopped = false

    private val refreshReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == ACTION_WIDGET_REFRESH) refresh()
        }
    }

    fun start() {
        val filter = IntentFilter(ACTION_WIDGET_REFRESH)
        if (Build.VERSION.SDK_INT >= 33) {
            service.registerReceiver(refreshReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            // Flags only exist from API 33; the broadcast is package-scoped via setPackage.
            @Suppress("UnspecifiedRegisterReceiverFlag")
            service.registerReceiver(refreshReceiver, filter)
        }
        onPlaybackChanged()
    }

    fun stop() {
        stopped = true
        runCatching { service.unregisterReceiver(refreshReceiver) }
        val sink = sinkOrNull() ?: return
        if (!sink.widgetsPlaced()) return
        sink.publish(WidgetState.Empty)
    }

    fun onStartCommand(intent: Intent?) {
        if (intent?.action == ACTION_WIDGET_RESUME) resumeFromWidget()
    }

    fun onPlaybackChanged() {
        maybeRetirePlaceholder()
        val sink = sinkOrNull() ?: return
        if (!sink.widgetsPlaced()) return
        scope.launch { push(sink, force = false) }
    }

    private fun refresh() {
        val sink = sinkOrNull() ?: return
        if (!sink.widgetsPlaced()) return
        scope.launch { push(sink, force = true) }
    }

    private suspend fun push(sink: NowPlayingWidgetSink, force: Boolean) {
        mutex.withLock {
            if (stopped || !sink.widgetsPlaced()) return
            val next = mapWidgetState(readInput())
            val now = SystemClock.elapsedRealtime()
            val elapsed = if (lastAtMs == 0L) Long.MAX_VALUE else now - lastAtMs
            if (!shouldPushWidget(last, next, elapsed, force = force)) return
            last = next
            lastAtMs = now
            sink.publish(next)
        }
    }

    private fun resumeFromWidget() {
        promoteForeground()
        scope.launch {
            val started = resumeOrOpen()
            if (!started) {
                openApp()
                demote()
            } else {
                Handler(service.mainLooper).postDelayed({
                    val exo = player()
                    val active = exo != null && exo.mediaItemCount > 0 && (exo.isPlaying || exo.playWhenReady)
                    if (!active) demote() else maybeRetirePlaceholder()
                }, 4_000)
            }
        }
    }

    private suspend fun resumeOrOpen(): Boolean {
        val controller = GlobalContext.getOrNull()?.getOrNull<AndroidPlayerController>() ?: return false
        val state = controller.state.value
        if (state.queue.isNotEmpty() && state.currentIndex >= 0) {
            if (!state.isPlaying) controller.toggle()
            return true
        }
        val saved = withContext(Dispatchers.IO) { readResumeFile() } ?: return false
        controller.restorePaused(
            saved.mediaIds.map(::CopyId),
            saved.index,
            saved.positionMs,
            saved.shuffle,
            saved.repeat,
        )
        controller.toggle()
        return true
    }

    private suspend fun readInput(): WidgetPlayback {
        val exo = player() ?: return WidgetPlayback.Empty
        val item = exo.currentMediaItem
        if (item == null || exo.mediaItemCount <= 0) return WidgetPlayback.Empty
        val id = item.mediaId
        return try {
            val dao = GlobalContext.getOrNull()?.getOrNull<LibraryDao>()
            val track = if (dao != null && id.isNotEmpty()) dao.track(id) else null
            val local = if (dao != null && id.isNotEmpty()) dao.localAudio(id) else null
            WidgetPlayback(
                title = widgetTitle(track?.title, item.mediaMetadata.title?.toString(), id),
                artist = widgetArtist(track?.artistDisplay, item.mediaMetadata.artist?.toString())
                    .ifBlank { service.getString(R.string.player_unknown_artist) },
                isPlaying = exo.isPlaying,
                hasMedia = true,
                artworkKey = trackArtworkUri(local?.mediaStoreId, local?.mediaStoreAlbumId),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            WidgetPlayback(
                title = widgetTitle(null, item.mediaMetadata.title?.toString(), id),
                artist = widgetArtist(null, item.mediaMetadata.artist?.toString()),
                isPlaying = exo.isPlaying,
                hasMedia = true,
                artworkKey = null,
            )
        }
    }

    private fun readResumeFile(): ResumeState? = try {
        val file = File(service.applicationContext.noBackupFilesDir, PLAYBACK_RESUME_FILE_NAME)
        if (!file.isFile) null else ResumeCodec.decode(file.readText())
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private fun openApp() {
        val launch = service.packageManager.getLaunchIntentForPackage(service.packageName) ?: return
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        service.startActivity(launch)
    }

    private fun promoteForeground() {
        if (placeholderShown) return
        val channelId = "nava.widget"
        val manager = service.getSystemService(NotificationManager::class.java)
        val label = service.applicationInfo.loadLabel(service.packageManager)
        if (manager.getNotificationChannel(channelId) == null) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, label, NotificationManager.IMPORTANCE_LOW),
            )
        }
        val notification = Notification.Builder(service, channelId)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(label)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            service.startForeground(PLACEHOLDER_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            service.startForeground(PLACEHOLDER_ID, notification)
        }
        placeholderShown = true
    }

    private fun demote() {
        if (!placeholderShown) return
        placeholderShown = false
        service.stopForeground(Service.STOP_FOREGROUND_REMOVE)
        val exo = player()
        val active = exo != null && exo.mediaItemCount > 0 && (exo.isPlaying || exo.playWhenReady)
        if (!active) service.stopSelf()
    }

    private fun maybeRetirePlaceholder() {
        val exo = player() ?: return
        if (!placeholderShown) return
        if (exo.mediaItemCount > 0 && (exo.isPlaying || exo.playWhenReady)) {
            placeholderShown = false
            Handler(service.mainLooper).postDelayed({
                service.getSystemService(NotificationManager::class.java).cancel(PLACEHOLDER_ID)
            }, 500)
        }
    }

    private fun sinkOrNull(): NowPlayingWidgetSink? =
        GlobalContext.getOrNull()?.getOrNull()

    private companion object {
        const val PLACEHOLDER_ID = 91
    }
}

interface NowPlayingWidgetSink {
    fun widgetsPlaced(): Boolean
    fun publish(state: WidgetState)
}

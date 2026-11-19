// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import android.content.Context
import io.github.sirtypeofficial.nava.database.LibraryDao
import io.github.sirtypeofficial.nava.model.DisplayMetadataNormalizer
import io.github.sirtypeofficial.nava.model.UNKNOWN_CREDIT_BUCKET
import io.github.sirtypeofficial.nava.player.DefaultQueueManager
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueManager
import io.github.sirtypeofficial.nava.player.ResumeState
import io.github.sirtypeofficial.nava.player.SleepTimer
import io.github.sirtypeofficial.nava.player.ArmedSleep
import io.github.sirtypeofficial.nava.player.LoudnessStore
import io.github.sirtypeofficial.nava.player.SleepTimerStore
import io.github.sirtypeofficial.nava.local.isShizukuPlaybackUri
import io.github.sirtypeofficial.nava.local.platform.ShizukuAudioGate
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.resolvedEqualizerCatalog
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.module.Module
import org.koin.dsl.module

internal suspend fun playbackMetadata(dao: LibraryDao, copyId: String): PlaybackMetadata? {
    val track = dao.track(copyId) ?: return null
    val local = dao.localAudio(copyId)
    val telegram = dao.telegramAudio(copyId)
    val fileName = local?.displayPath ?: telegram?.fileName
    val shown = DisplayMetadataNormalizer.present(track.title, track.artistDisplay, track.albumDisplay, fileName)
    val artist = shown.artist.takeIf { it.isNotBlank() && it != UNKNOWN_CREDIT_BUCKET }
    val album = shown.album.takeIf { it.isNotBlank() && it != UNKNOWN_CREDIT_BUCKET }
    return PlaybackMetadata(
        title = shown.title.takeIf { it.isNotBlank() },
        artist = artist,
        albumTitle = album,
        albumArtist = artist?.takeIf { album != null },
        durationMs = track.durationMs.takeIf { it > 0L },
        artworkUri = trackArtworkUri(local?.mediaStoreId, local?.mediaStoreAlbumId) ?: imageFileUri(telegram?.localPath),
    )
}

private fun imageFileUri(path: String?): String? {
    val value = path?.takeIf { it.isNotBlank() } ?: return null
    val ext = value.substringAfterLast('.', "").lowercase()
    if (ext !in setOf("jpg", "jpeg", "png", "webp")) return null
    return if (value.startsWith("content:") || value.startsWith("file:")) value else "file://$value"
}

fun playerModule(context: Context): Module = module {
    single { EqualizerStatus() }
    single {
        val koin = getKoin()
        PlayerStartup(
            startResume = { koin.get<PlaybackResume>().start() },
            startEqualizer = { scope ->
                scope.launch {
                    val settings = koin.get<SettingsRepository>()
                    val status = koin.get<EqualizerStatus>()
                    val cached = settings.equalizerCatalog.first()
                    val live = probeEqualizer(0)
                    val resolved = resolvedEqualizerCatalog(cached, live)
                    if (resolved != null) {
                        status.show(resolved)
                        if (live != null && (live.presets.isNotEmpty() || live.bandCount > 0)) {
                            settings.setEqualizerCatalog(live)
                        }
                    } else {
                        status.support.value = EqualizerSupport.Missing
                    }
                }
            },
        )
    }
    single<LoudnessStore> {
        val appContext = context.applicationContext
        FileLoudnessStore(File(appContext.noBackupFilesDir, LOUDNESS_FILE_NAME))
    }
    single<SleepTimerStore> {
        val appContext = context.applicationContext
        val file = lazy { FileSleepTimerStore(File(appContext.noBackupFilesDir, SLEEP_TIMER_FILE_NAME)) }
        object : SleepTimerStore {
            override fun read(): ArmedSleep? = file.value.read()
            override fun write(armed: ArmedSleep?) = file.value.write(armed)
        }
    }
    single {
        val store = get<SleepTimerStore>()
        val gate = Mutex()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        SleepTimer(
            clock = { System.currentTimeMillis() },
            persist = { armed ->
                scope.launch {
                    try {
                        gate.withLock { store.write(armed) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                    }
                }
            },
        )
    }
    single { DefaultQueueManager() }
    single<QueueManager> { get<DefaultQueueManager>() }
    single<PlayerClient> { MediaControllerPlayerClient(context) }
    single { TelegramPlaybackIndex() }
    single {
        val index = get<TelegramPlaybackIndex>()
        val koin = getKoin()
        AndroidPlayerController(
            queue = get(),
            client = get(),
            sleep = get(),
            uriOf = { copyId -> playbackUri(copyId, index.fileId(copyId), index.linkedPath(copyId)) },
            metaOf = { copyId ->
                runBlocking(Dispatchers.IO) {
                    playbackMetadata(koin.get(), copyId.value)
                }
            },
            blocked = { uri -> isShizukuPlaybackUri(uri) && !ShizukuAudioGate.canPlay() },
            present = { uri -> uriStillPresent(context, uri) },
        )
    }
    single<PlayerController> { get<AndroidPlayerController>() }
    single {
        val appContext = context.applicationContext
        val store = object : ResumeStore {
            private val delegate by lazy {
                FileResumeStore(File(appContext.noBackupFilesDir, PLAYBACK_RESUME_FILE_NAME))
            }

            override fun read(): ResumeState? = delegate.read()

            override fun write(state: ResumeState?) = delegate.write(state)
        }
        PlaybackResume(
            controller = get(),
            store = store,
            sleep = get(),
            sleepStore = get(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        )
    }
}

/**
 * Playback resume and the equalizer probe. Created only when [start] is called,
 * after the first frame, so Room and the settings file stay off the main thread
 * during [android.app.Application.onCreate].
 */
class PlayerStartup(
    private val startResume: () -> Unit,
    private val startEqualizer: (CoroutineScope) -> Unit,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val started = AtomicBoolean(false)

    fun start() {
        if (!started.compareAndSet(false, true)) return
        startResume()
        startEqualizer(scope)
    }
}

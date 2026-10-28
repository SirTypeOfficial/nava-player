// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import android.content.Context
import io.github.sirtypeofficial.nava.player.DefaultQueueManager
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueManager
import io.github.sirtypeofficial.nava.player.ResumeState
import io.github.sirtypeofficial.nava.player.SleepTimer
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.resolvedEqualizerCatalog
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.module.Module
import org.koin.dsl.module

fun playerModule(context: Context): Module = module {
    single { EqualizerStatus() }
    single(createdAtStart = true) {
        val status = get<EqualizerStatus>()
        val koin = getKoin()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope.launch {
            val settings = koin.get<SettingsRepository>()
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
        scope
    }
    single { SleepTimer(clock = { System.currentTimeMillis() }) }
    single { DefaultQueueManager() }
    single<QueueManager> { get<DefaultQueueManager>() }
    single<PlayerClient> { MediaControllerPlayerClient(context) }
    single { TelegramPlaybackIndex() }
    single {
        val index = get<TelegramPlaybackIndex>()
        AndroidPlayerController(
            queue = get(),
            client = get(),
            sleep = get(),
            uriOf = { copyId -> playbackUri(copyId, index.fileId(copyId)) },
        )
    }
    single<PlayerController> { get<AndroidPlayerController>() }
    single(createdAtStart = true) {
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
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        ).also { it.start() }
    }
}

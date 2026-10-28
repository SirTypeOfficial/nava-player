// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import android.content.Context
import io.github.sirtypeofficial.nava.player.DefaultQueueManager
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueManager
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module

fun playerModule(context: Context): Module = module {
    single { EqualizerStatus() }
    single { DefaultQueueManager() }
    single<QueueManager> { get<DefaultQueueManager>() }
    single<PlayerClient> { MediaControllerPlayerClient(context) }
    single { TelegramPlaybackIndex() }
    single {
        val index = get<TelegramPlaybackIndex>()
        AndroidPlayerController(get(), get()) { copyId -> playbackUri(copyId, index.fileId(copyId)) }
    }
    single<PlayerController> { get<AndroidPlayerController>() }
    single(createdAtStart = true) {
        PlaybackResume(
            controller = get(),
            store = FileResumeStore(File(context.noBackupFilesDir, "playback-resume.txt")),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        ).also { it.start() }
    }
}

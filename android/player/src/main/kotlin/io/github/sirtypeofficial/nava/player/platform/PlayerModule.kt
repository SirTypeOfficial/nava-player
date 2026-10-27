// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player.platform

import android.content.Context
import io.github.sirtypeofficial.nava.player.DefaultQueueManager
import io.github.sirtypeofficial.nava.player.PlayerController
import io.github.sirtypeofficial.nava.player.QueueManager
import org.koin.core.module.Module
import org.koin.dsl.module

fun playerModule(context: Context): Module = module {
    single { DefaultQueueManager() }
    single<QueueManager> { get<DefaultQueueManager>() }
    single<PlayerClient> { MediaControllerPlayerClient(context) }
    single<PlayerController> { AndroidPlayerController(get(), get()) }
}

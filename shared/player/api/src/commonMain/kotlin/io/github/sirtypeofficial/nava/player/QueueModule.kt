// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.player

import org.koin.core.module.Module
import org.koin.dsl.module

fun queueModule(): Module = module {
    single { DefaultQueueManager() }
    single<QueueManager> { get<DefaultQueueManager>() }
}

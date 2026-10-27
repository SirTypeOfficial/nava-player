// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava

import android.app.Application
import io.github.sirtypeofficial.nava.database.databaseModule
import io.github.sirtypeofficial.nava.database.dispatchersModule
import io.github.sirtypeofficial.nava.database.openNavaDatabase
import io.github.sirtypeofficial.nava.library.libraryModule
import io.github.sirtypeofficial.nava.local.MusicSource
import io.github.sirtypeofficial.nava.local.platform.MediaStoreMusicSource
import io.github.sirtypeofficial.nava.local.platform.localModule
import io.github.sirtypeofficial.nava.model.DefaultNavaDispatchers
import io.github.sirtypeofficial.nava.player.platform.playerModule
import org.koin.core.context.startKoin

class NavaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val dispatchers = DefaultNavaDispatchers()
        val koin = startKoin {
            modules(
                dispatchersModule(dispatchers),
                databaseModule(openNavaDatabase(this@NavaApplication, dispatchers.io)),
                libraryModule(),
                localModule(this@NavaApplication),
                playerModule(this@NavaApplication),
            )
        }.koin
        (koin.get<MusicSource>() as MediaStoreMusicSource).start()
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.startup

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import io.github.sirtypeofficial.nava.database.databaseModule
import io.github.sirtypeofficial.nava.player.platform.playerModule
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.settingsModule
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class)
class StartupGraphTest {
    @After
    fun tearDown() {
        runCatching { stopKoin() }
    }

    @Test
    fun startKoinDoesNotOpenTheDatabase() {
        val app = RuntimeEnvironment.getApplication()
        var opens = 0
        startKoin {
            modules(
                databaseModule {
                    opens++
                    error("database opened during startKoin")
                },
                playerModule(app),
            )
        }
        assertEquals(0, opens)
    }

    @Test
    fun settingsFileIsOpenedOffTheCallerThread() = runBlocking {
        val caller = Thread.currentThread()
        val touched = CompletableDeferred<Thread>()
        val base = RuntimeEnvironment.getApplication()
        val context = object : ContextWrapper(base) {
            override fun getApplicationContext(): Context = this

            override fun getFilesDir(): File {
                if (!touched.isCompleted) touched.complete(Thread.currentThread())
                val dir = File(base.cacheDir, "settings-probe")
                dir.mkdirs()
                return dir
            }
        }
        startKoin { modules(settingsModule(context)) }
        val repository = GlobalContext.get().get<SettingsRepository>()
        val job = launch(Dispatchers.Unconfined) { repository.crashReportsEnabled.first() }
        val thread = withTimeoutOrNull(3_000) { touched.await() }
        job.cancel()
        assertNotNull(thread)
        assertNotEquals(caller, thread)
    }
}

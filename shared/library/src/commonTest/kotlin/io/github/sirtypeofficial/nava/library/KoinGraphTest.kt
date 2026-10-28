// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.databaseModule
import io.github.sirtypeofficial.nava.database.dispatchersModule
import io.github.sirtypeofficial.nava.database.openInMemoryNavaDatabase
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.dsl.koinApplication
import org.koin.test.check.checkModules

class KoinGraphTest {
    @Suppress("DEPRECATION")
    @Test
    fun checkModulesResolvesDispatchersAndLibraryRepository() {
        val db = openInMemoryNavaDatabase(Dispatchers.IO)
        try {
            val graph = listOf(
                dispatchersModule(TestDispatchers(Dispatchers.IO)),
                databaseModule(db),
                libraryModule(),
            )
            val app = koinApplication { modules(graph) }
            assertNotNull(app.koin.get<NavaDispatchers>())
            assertNotNull(app.koin.get<LibraryRepository>())
            assertNotNull(app.koin.get<PlaylistRepository>())
            assertNotNull(app.koin.get<FavoritesRepository>())
            assertNotNull(app.koin.get<PlayStatsRepository>())
            assertNotNull(app.koin.get<SmartPlaylists>())
            assertNotNull(app.koin.get<HomeRepository>())
            app.close()
            koinApplication(createEagerInstances = false) {
                modules(graph)
                checkModules()
            }
        } finally {
            db.close()
        }
    }
}

private class TestDispatchers(private val dispatcher: CoroutineDispatcher) : NavaDispatchers {
    override val main: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val tdlib: CoroutineDispatcher = dispatcher
}

// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.LibraryDao
import io.github.sirtypeofficial.nava.database.PinnedFolderDao
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module

fun libraryModule(): Module = module {
    single<LibraryRepository> {
        val dispatchers = get<NavaDispatchers>()
        LibraryRepositoryImpl(
            get<LibraryDao>(),
            sharingScope = CoroutineScope(SupervisorJob() + dispatchers.default),
            searchContext = dispatchers.default,
        )
    }
    single<PinnedFolderRepository> {
        PinnedFolderRepositoryImpl(get(), get(), { System.currentTimeMillis() })
    }
    single { PlaybackCatalog(get(), get(), get()) }
    single<PlaylistRepository> { PlaylistRepositoryImpl(get()) { System.currentTimeMillis() } }
    single<FavoritesRepository> { FavoritesRepositoryImpl(get()) { System.currentTimeMillis() } }
    single<PlayStatsRepository> { PlayStatsRepositoryImpl(get()) }
    single {
        val library = get<LibraryRepository>()
        SmartPlaylists(
            dao = get(),
            clock = { System.currentTimeMillis() },
            indexedCopyIds = { library.indexedCopyIds() },
        )
    }
    single<HomeRepository> {
        HomeRepositoryImpl(
            library = get(),
            playlists = get(),
            clock = { System.currentTimeMillis() },
            pinned = get<PinnedFolderDao>(),
        )
    }
}

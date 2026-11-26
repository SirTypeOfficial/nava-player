// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.LibraryDao
import io.github.sirtypeofficial.nava.database.PinnedFolderDao
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import org.koin.core.module.Module
import org.koin.dsl.module

fun libraryModule(): Module = module {
    single<LibraryRepository> {
        LibraryRepositoryImpl(get<LibraryDao>(), searchContext = get<NavaDispatchers>().default)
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

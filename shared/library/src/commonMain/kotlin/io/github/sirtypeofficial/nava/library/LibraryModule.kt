// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import io.github.sirtypeofficial.nava.database.LibraryDao
import org.koin.core.module.Module
import org.koin.dsl.module

fun libraryModule(): Module = module {
    single<LibraryRepository> { LibraryRepositoryImpl(get<LibraryDao>()) }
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
        )
    }
}

// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.database

import io.github.sirtypeofficial.nava.model.DefaultNavaDispatchers
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import org.koin.core.module.Module
import org.koin.dsl.module

fun dispatchersModule(dispatchers: NavaDispatchers = DefaultNavaDispatchers()): Module = module {
    single { dispatchers }
}

fun databaseModule(database: NavaDatabase): Module = module {
    single { database }
    single<LibraryDao> { get<NavaDatabase>().libraryDao() }
    single<PlaylistDao> { get<NavaDatabase>().playlistDao() }
}

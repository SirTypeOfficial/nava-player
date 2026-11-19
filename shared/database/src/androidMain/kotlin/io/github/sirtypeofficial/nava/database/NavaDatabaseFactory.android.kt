// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.database

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlin.coroutines.CoroutineContext

fun openNavaDatabase(context: Context, queryContext: CoroutineContext): NavaDatabase {
    val appContext = context.applicationContext
    val path = appContext.getDatabasePath("nava.db").absolutePath
    return Room.databaseBuilder<NavaDatabase>(
        context = appContext,
        name = path,
    )
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(queryContext)
        .addMigrations(Migration1To2, Migration2To3, Migration3To4, Migration4To5, Migration5To6, Migration6To7, Migration7To8, Migration8To9)
        .addCallback(LibraryMetaSeed)
        .build()
}

actual fun openInMemoryNavaDatabase(queryContext: CoroutineContext): NavaDatabase =
    Room.inMemoryDatabaseBuilder<NavaDatabase>(context = HostMemoryContext())
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(queryContext)
        .addMigrations(Migration1To2, Migration2To3, Migration3To4, Migration4To5, Migration5To6, Migration6To7, Migration7To8, Migration8To9)
        .addCallback(LibraryMetaSeed)
        .build()

actual fun openNavaDatabaseFile(path: String, queryContext: CoroutineContext): NavaDatabase =
    Room.databaseBuilder<NavaDatabase>(context = HostMemoryContext(), name = path)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(queryContext)
        .addMigrations(Migration1To2, Migration2To3, Migration3To4, Migration4To5, Migration5To6, Migration6To7, Migration7To8, Migration8To9)
        .addCallback(LibraryMetaSeed)
        .build()

// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.local.platform

import android.content.Context
import android.provider.DocumentsContract
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.local.MusicSource
import io.github.sirtypeofficial.nava.local.TelegramDownloadLocations
import io.github.sirtypeofficial.nava.local.telegramGrantKind
import io.github.sirtypeofficial.nava.model.CrashReporter
import io.github.sirtypeofficial.nava.model.NavaDispatchers
import io.github.sirtypeofficial.nava.model.NoopCrashReporter
import io.github.sirtypeofficial.nava.settings.LibraryScanFilter
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module

internal fun LibraryScanFilter.withoutTelegramIncludeRules(): LibraryScanFilter = copy(
    includeFolders = includeFolders.filterNot { TelegramDownloadLocations.classify(it) != null }.toSet()
)

fun localModule(context: Context): Module = module {
    single<MusicSource> {
        val dispatchers = get<NavaDispatchers>()
        val settings = get<SettingsRepository>()
        val repository = get<LibraryRepository>()
        MediaStoreMusicSource(
            context = context,
            repository = repository,
            scope = CoroutineScope(SupervisorJob() + dispatchers.io),
            io = dispatchers.io,
            scanFilter = { settings.libraryScan.first().withoutTelegramIncludeRules() },
            crashReporter = getOrNull<CrashReporter>() ?: NoopCrashReporter,
            indexExternal = { onProgress ->
                ExternalLibraryIndexer(
                    repository = repository,
                    context = context,
                    sources = { persistedTelegramSources(context) + shizukuSourceIfReady(context) },
                    minDurationMs = { settings.libraryScan.first().minDuration.millis },
                    onProgress = onProgress,
                ).sync()
            },
        )
    }
}

internal fun persistedTelegramSources(context: Context): List<ExternalAudioSource> =
    context.contentResolver.persistedUriPermissions.mapNotNull { permission ->
        if (!permission.isReadPermission) return@mapNotNull null
        val uri = permission.uri
        val documentId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
        val kind = documentId?.let(::telegramGrantKind) ?: telegramGrantKind(uri.toString())
        if (kind == null) return@mapNotNull null
        SafAudioSource(
            resolver = context.contentResolver,
            treeUri = uri,
            sourceId = "saf:$uri",
        )
    }

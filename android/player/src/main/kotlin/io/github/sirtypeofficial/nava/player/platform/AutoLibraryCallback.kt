// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package io.github.sirtypeofficial.nava.player.platform

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionError
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.PlaylistRepository
import io.github.sirtypeofficial.nava.library.SmartPlaylists
import io.github.sirtypeofficial.nava.player.SleepTimer
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

@OptIn(UnstableApi::class)
internal class AutoLibraryCallback(
    private val ownerPackage: String,
    sleep: SleepTimer,
    private val actions: BrowseActions,
    private val scope: CoroutineScope,
) : SleepSessionCallback(ownerPackage, sleep) {
    override fun onConnect(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
    ): MediaSession.ConnectionResult = when (
        mediaCallerAllowed(ownerPackage, controller.packageName, controller.uid)
    ) {
        MediaAccess.Owner -> super.onConnect(session, controller)
        MediaAccess.Browser -> libraryConnection(session, withSleep = false)
        MediaAccess.Denied -> MediaSession.ConnectionResult.reject()
    }

    override fun onGetLibraryRoot(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        params: MediaLibraryService.LibraryParams?,
    ): ListenableFuture<LibraryResult<MediaItem>> {
        if (!allowed(browser)) return denied()
        val entry = browseEntry(BrowseNode.Root, BrowseCatalog(), actions.labels())!!
        return Futures.immediateFuture(LibraryResult.ofItem(entry.toMediaItem(), styleParams(params, entry.childStyle)))
    }

    override fun onGetItem(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        mediaId: String,
    ): ListenableFuture<LibraryResult<MediaItem>> {
        if (!allowed(browser)) return denied()
        return io(libraryError(SessionError.ERROR_IO)) {
            val entry = actions.item(mediaId) ?: return@io libraryError(SessionError.ERROR_BAD_VALUE)
            LibraryResult.ofItem(entry.toMediaItem(), styleParams(null, entry.childStyle))
        }
    }

    override fun onGetChildren(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String,
        page: Int,
        pageSize: Int,
        params: MediaLibraryService.LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
        if (!allowed(browser)) return denied()
        return io(libraryError(SessionError.ERROR_IO)) {
            when (val result = actions.children(parentId, page, pageSize)) {
                BrowseListResult.BadId -> libraryError(SessionError.ERROR_BAD_VALUE)
                is BrowseListResult.Ok -> LibraryResult.ofItemList(
                    result.entries.map { it.toMediaItem() },
                    styleParams(params, BrowseMediaIds.decode(parentId)?.let(::browseChildStyle)),
                )
            }
        }
    }

    override fun onSubscribe(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String,
        params: MediaLibraryService.LibraryParams?,
    ): ListenableFuture<LibraryResult<Void>> {
        if (!allowed(browser)) return denied()
        val node = BrowseMediaIds.decode(parentId) ?: return Futures.immediateFuture(libraryError(SessionError.ERROR_BAD_VALUE))
        return io(libraryError(SessionError.ERROR_IO)) {
            val count = when (val result = actions.children(parentId, page = 0, pageSize = Int.MAX_VALUE)) {
                is BrowseListResult.Ok -> result.entries.size
                BrowseListResult.BadId -> 0
            }
            val hinted = styleParams(params, browseChildStyle(node))
            withContext(Dispatchers.Main.immediate) {
                session.notifyChildrenChanged(browser, parentId, count, hinted)
            }
            LibraryResult.ofVoid()
        }
    }

    override fun onSearch(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        params: MediaLibraryService.LibraryParams?,
    ): ListenableFuture<LibraryResult<Void>> {
        if (!allowed(browser)) return denied()
        return io(libraryError(SessionError.ERROR_IO)) {
            val count = actions.search(query, page = 0, pageSize = Int.MAX_VALUE).size
            withContext(Dispatchers.Main.immediate) {
                session.notifySearchResultChanged(browser, query, count, params)
            }
            LibraryResult.ofVoid()
        }
    }

    override fun onGetSearchResult(
        session: MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        page: Int,
        pageSize: Int,
        params: MediaLibraryService.LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
        if (!allowed(browser)) return denied()
        return io(libraryError(SessionError.ERROR_IO)) {
            val entries = actions.search(query, page, pageSize)
            LibraryResult.ofItemList(entries.map { it.toMediaItem() }, params)
        }
    }

    override fun onAddMediaItems(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: List<MediaItem>,
    ): ListenableFuture<List<MediaItem>> = io(mediaItems) {
        val resolved = actions.resolve(mediaItems.map { it.toRequest() }, startIndex = 0, startPositionMs = 0L)
        if (resolved.passthrough) mediaItems else resolved.tracks.map { it.toPlayableItem() }
    }

    override fun onSetMediaItems(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: List<MediaItem>,
        startIndex: Int,
        startPositionMs: Long,
    ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
        val fallback = MediaSession.MediaItemsWithStartPosition(mediaItems, startIndex, startPositionMs)
        return io(fallback) {
            val resolved = actions.resolve(mediaItems.map { it.toRequest() }, startIndex, startPositionMs)
            if (resolved.passthrough) {
                fallback
            } else {
                MediaSession.MediaItemsWithStartPosition(
                    resolved.tracks.map { it.toPlayableItem() },
                    resolved.startIndex,
                    resolved.startPositionMs,
                )
            }
        }
    }

    private fun allowed(controller: MediaSession.ControllerInfo): Boolean =
        mediaCallerAllowed(ownerPackage, controller.packageName, controller.uid) != MediaAccess.Denied

    private fun <T> io(fallback: T, block: suspend () -> T): ListenableFuture<T> =
        scope.future(Dispatchers.IO) {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                fallback
            }
        }
}

@OptIn(UnstableApi::class)
private fun MediaItem.toRequest(): MediaRequest =
    MediaRequest(
        mediaId = mediaId,
        uri = localConfiguration?.uri?.toString(),
        title = mediaMetadata.title?.toString(),
    )

private fun <T : Any> libraryError(code: Int): LibraryResult<T> =
    LibraryResult.ofError<T>(SessionError(code, "Library request failed"))

private fun <T : Any> denied(): ListenableFuture<LibraryResult<T>> =
    Futures.immediateFuture(libraryError(SessionError.ERROR_PERMISSION_DENIED))

internal fun navaBrowseCallback(
    context: Context,
    ownerPackage: String,
    sleep: SleepTimer,
    scope: CoroutineScope,
): AutoLibraryCallback {
    val koin = GlobalContext.get()
    val loader = RepositoryBrowseLoader(
        library = koin.get<LibraryRepository>(),
        playlists = koin.get<PlaylistRepository>(),
        smart = koin.get<SmartPlaylists>(),
        settings = koin.get<SettingsRepository>(),
        telegramIndex = koin.get<TelegramPlaybackIndex>(),
        labelsOf = { browseLabels(context) },
    )
    return AutoLibraryCallback(
        ownerPackage = ownerPackage,
        sleep = sleep,
        actions = BrowseActions(loader),
        scope = scope,
    )
}

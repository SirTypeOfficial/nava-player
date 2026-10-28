// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.playlist

import androidx.lifecycle.viewModelScope
import io.github.sirtypeofficial.nava.library.FavoriteSource
import io.github.sirtypeofficial.nava.library.M3uCopy
import io.github.sirtypeofficial.nava.library.M3uImportResult
import io.github.sirtypeofficial.nava.library.PlaylistDetail
import io.github.sirtypeofficial.nava.library.PlaylistRepository
import io.github.sirtypeofficial.nava.library.PlaylistTrack
import io.github.sirtypeofficial.nava.library.SmartPlaylistRow
import io.github.sirtypeofficial.nava.library.UserPlaylist
import androidx.paging.testing.asSnapshot
import io.github.sirtypeofficial.nava.library.LibraryPaging
import io.github.sirtypeofficial.nava.library.libraryListPagingSource
import io.github.sirtypeofficial.nava.model.CopyId
import io.github.sirtypeofficial.nava.model.PlaylistId
import io.github.sirtypeofficial.nava.player.QueueContext
import io.github.sirtypeofficial.nava.ui.FakeFavoritesRepository
import io.github.sirtypeofficial.nava.ui.FakePlayerController
import io.github.sirtypeofficial.nava.ui.runVmTest
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import androidx.paging.Pager
import androidx.paging.PagingData
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistListViewModelTest {
    @Test
    fun `lists playlists and rejects a blank name`() = runVmTest {
        val repository = FakePlaylistRepository()
        val smart = FakeSmartPlaylistSource()
        smart.rows = mapOf(SmartList.Favorites to listOf(smartRow("a"), smartRow("b")))
        val viewModel = PlaylistListViewModel(repository, smart, dispatcher())
        try {
            advanceUntilIdle()
            assertEquals(2, viewModel.state.value.counts[SmartList.Favorites])
            assertEquals(0, viewModel.state.value.counts[SmartList.NeverPlayed])
            viewModel.create("  ")
            advanceUntilIdle()
            assertTrue(viewModel.state.value.nameError)
            assertTrue(repository.created.isEmpty())
            viewModel.create("Night")
            advanceUntilIdle()
            assertFalse(viewModel.state.value.nameError)
            assertTrue(viewModel.state.value.nameSaved)
            assertEquals(listOf("Night"), repository.created)
            assertEquals(listOf("Night"), viewModel.state.value.playlists.map { it.name })
        } finally {
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
        }
    }

    @Test
    fun `import reports matches and skips`() = runVmTest {
        val repository = FakePlaylistRepository()
        repository.importResult = M3uImportResult(
            matched = listOf(M3uCopy("c", "k", "Song", 1, "/a")),
            skipped = 2,
            playlistId = PlaylistId("p1"),
        )
        val viewModel = PlaylistListViewModel(repository, FakeSmartPlaylistSource(), dispatcher())
        try {
            viewModel.import("Mix", "#EXTM3U")
            advanceUntilIdle()
            val notice = viewModel.state.value.notice
            assertEquals(1, notice?.matched)
            assertEquals(2, notice?.skipped)
            assertEquals(false, notice?.error)
            repository.importResult = M3uImportResult(emptyList(), 3, null)
            viewModel.import("Empty", "missing")
            advanceUntilIdle()
            assertEquals(true, viewModel.state.value.notice?.error)
            assertEquals(listOf("Mix" to "#EXTM3U", "Empty" to "missing"), repository.imports)
        } finally {
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
        }
    }
}

class PlaylistDetailViewModelTest {
    @Test
    fun `plays inside the playlist and reorders`() = runVmTest {
        val repository = FakePlaylistRepository()
        repository.detail.value = PlaylistDetail(
            id = PlaylistId("p1"),
            name = "Night",
            createdAtMs = 0,
            updatedAtMs = 0,
            entries = listOf(
                PlaylistTrack(0, "c1", CopyId("a"), "/a", "A", 1),
                PlaylistTrack(1, "c2", CopyId("b"), "nava://telegram/file/1", "B", 2),
            ),
        )
        val player = FakePlayerController()
        val viewModel = PlaylistDetailViewModel("p1", null, repository, FakeSmartPlaylistSource(), player, dispatcher())
        try {
            advanceUntilIdle()
            assertEquals("Night", viewModel.state.value.title)
            assertTrue(viewModel.state.value.editable)
            assertEquals(FavoriteSource.Telegram, viewModel.tracks.asSnapshot()[1].source)
            viewModel.playAt(1)
            advanceUntilIdle()
            val played = player.plays.single()
            assertEquals(listOf(CopyId("a"), CopyId("b")), played.copyIds)
            assertEquals(1, played.startIndex)
            assertFalse(played.shuffle)
            assertEquals(QueueContext.Playlist("p1"), played.context)
            viewModel.playAll(shuffle = true)
            advanceUntilIdle()
            assertTrue(player.plays.last().shuffle)
            assertEquals(0, player.plays.last().startIndex)
            viewModel.moveUp(1)
            viewModel.remove(0)
            viewModel.rename(" ")
            advanceUntilIdle()
            assertEquals(listOf(Triple("p1", 1, 0)), repository.moved)
            assertEquals(listOf("p1" to 0), repository.removed)
            assertTrue(viewModel.state.value.nameError)
            viewModel.rename("Day")
            viewModel.delete()
            advanceUntilIdle()
            assertEquals(listOf("p1" to "Day"), repository.renamed)
            assertEquals(listOf("p1"), repository.deleted)
            assertTrue(viewModel.state.value.deleted)
        } finally {
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
        }
    }

    @Test
    fun `drag move persists positions and ignores a no-op`() = runVmTest {
        val repository = FakePlaylistRepository()
        repository.detail.value = PlaylistDetail(
            id = PlaylistId("p1"),
            name = "Night",
            createdAtMs = 0,
            updatedAtMs = 0,
            entries = listOf(
                PlaylistTrack(0, "c1", CopyId("a"), "/a", "A", 1),
                PlaylistTrack(1, "c2", CopyId("b"), "/b", "B", 2),
            ),
        )
        val viewModel = PlaylistDetailViewModel("p1", null, repository, FakeSmartPlaylistSource(), FakePlayerController(), dispatcher())
        try {
            advanceUntilIdle()
            viewModel.beginEdit()
            advanceUntilIdle()
            viewModel.move(0, 0)
            viewModel.move(4, 1)
            viewModel.move(0, 1)
            advanceUntilIdle()
            assertEquals(listOf(Triple("p1", 0, 1)), repository.moved)
        } finally {
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
        }
    }

    @Test
    fun `smart list is read only and plays its order`() = runVmTest {
        val smart = FakeSmartPlaylistSource()
        smart.rows = mapOf(SmartList.RecentlyPlayed to listOf(smartRow("s1")))
        val player = FakePlayerController()
        val repository = FakePlaylistRepository()
        val viewModel = PlaylistDetailViewModel(null, SmartList.RecentlyPlayed, repository, smart, player, dispatcher())
        try {
            advanceUntilIdle()
            assertFalse(viewModel.state.value.editable)
            assertEquals(listOf("s1"), viewModel.tracks.asSnapshot().map { it.title })
            viewModel.playAt(0)
            advanceUntilIdle()
            assertEquals(QueueContext.Playlist("smart:recently_played"), player.plays.single().context)
            viewModel.moveUp(0)
            viewModel.delete()
            advanceUntilIdle()
            assertTrue(repository.moved.isEmpty())
            assertTrue(repository.deleted.isEmpty())
        } finally {
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
        }
    }

    @Test
    fun `missing playlist is reported`() = runVmTest {
        val viewModel = PlaylistDetailViewModel("gone", null, FakePlaylistRepository(), FakeSmartPlaylistSource(), FakePlayerController(), dispatcher())
        try {
            advanceUntilIdle()
            assertTrue(viewModel.state.value.missing)
            assertFalse(viewModel.state.value.loading)
        } finally {
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
        }
    }

    @Test
    fun `play all uses every id not only the loaded page`() = runVmTest {
        val repository = FakePlaylistRepository()
        repository.pageLimit = 1
        repository.detail.value = PlaylistDetail(
            id = PlaylistId("p1"),
            name = "Night",
            createdAtMs = 0,
            updatedAtMs = 0,
            entries = listOf(
                PlaylistTrack(0, "c1", CopyId("a"), "/a", "A", 1),
                PlaylistTrack(1, "c2", CopyId("b"), "/b", "B", 2),
                PlaylistTrack(2, "c3", CopyId("c"), "/c", "C", 3),
            ),
        )
        val player = FakePlayerController()
        val viewModel = PlaylistDetailViewModel("p1", null, repository, FakeSmartPlaylistSource(), player, dispatcher())
        try {
            advanceUntilIdle()
            assertEquals(listOf("a"), viewModel.tracks.asSnapshot().map { it.copyId })
            viewModel.playAll(shuffle = false)
            advanceUntilIdle()
            assertEquals(listOf(CopyId("a"), CopyId("b"), CopyId("c")), player.plays.single().copyIds)
            assertEquals(0, player.plays.single().startIndex)
        } finally {
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
        }
    }
}

class SongActionsViewModelTest {
    @Test
    fun `toggles a favorite and adds a copy`() = runVmTest {
        val favorites = FakeFavoritesRepository()
        val playlists = FakePlaylistRepository()
        val viewModel = SongActionsViewModel(favorites, playlists, dispatcher())
        try {
            viewModel.toggle("cluster", FavoriteSource.Local)
            advanceUntilIdle()
            assertEquals(setOf("cluster"), viewModel.state.value.favoriteKeys)
            assertEquals("cluster" to FavoriteSource.Local, favorites.toggles.single())
            viewModel.open(CopyId("copy"))
            playlists.addCount = 0
            viewModel.add("p9")
            advanceUntilIdle()
            assertNull(viewModel.state.value.pendingCopyId)
            assertEquals(SongNotice.Added(0), viewModel.state.value.notice)
            assertEquals(listOf("p9" to listOf("copy")), playlists.added)
        } finally {
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
        }
    }

    @Test
    fun `new playlist from the sheet rejects a blank name`() = runVmTest {
        val playlists = FakePlaylistRepository()
        val viewModel = SongActionsViewModel(FakeFavoritesRepository(), playlists, dispatcher())
        try {
            viewModel.open(CopyId("copy"))
            viewModel.createAndAdd(" ")
            advanceUntilIdle()
            assertTrue(viewModel.state.value.nameError)
            assertTrue(playlists.created.isEmpty())
            viewModel.createAndAdd("Mix")
            advanceUntilIdle()
            assertEquals(listOf("Mix"), playlists.created)
            assertEquals(SongNotice.Added(1), viewModel.state.value.notice)
            assertNull(viewModel.state.value.pendingCopyId)
        } finally {
            viewModel.viewModelScope.cancel()
            advanceUntilIdle()
        }
    }
}

private fun TestScope.dispatcher() = StandardTestDispatcher(testScheduler)

private class FakeSmartPlaylistSource : SmartPlaylistSource {
    var rows: Map<SmartList, List<SmartPlaylistRow>> = emptyMap()
    override suspend fun rows(list: SmartList): List<SmartPlaylistRow> = rows[list].orEmpty()
}

private fun smartRow(id: String) = SmartPlaylistRow(
    clusterKey = "c-$id",
    copyId = id,
    title = id,
    addedAtMs = 0,
    sourceKind = "local",
    playCount = 1,
    lastPlayedAtMs = 1,
    favoritedAtMs = 1,
)

private class FakePlaylistRepository : PlaylistRepository {
    val lists = MutableStateFlow<List<UserPlaylist>>(emptyList())
    val detail = MutableStateFlow<PlaylistDetail?>(null)
    val created = mutableListOf<String>()
    val renamed = mutableListOf<Pair<String, String>>()
    val deleted = mutableListOf<String>()
    val added = mutableListOf<Pair<String, List<String>>>()
    val removed = mutableListOf<Pair<String, Int>>()
    val moved = mutableListOf<Triple<String, Int, Int>>()
    val imports = mutableListOf<Pair<String, String>>()
    var importResult = M3uImportResult(emptyList(), 0, null)
    var addCount = 1
    var pageLimit: Int? = null

    override suspend fun create(name: String): PlaylistId {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) throw IllegalArgumentException("blank")
        created += trimmed
        val id = PlaylistId("p${created.size}")
        lists.value = lists.value + UserPlaylist(id, trimmed, 0, 0, 0)
        return id
    }

    override suspend fun rename(id: PlaylistId, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) throw IllegalArgumentException("blank")
        renamed += id.value to trimmed
    }

    override suspend fun delete(id: PlaylistId) {
        deleted += id.value
    }

    override suspend fun addCopies(id: PlaylistId, copyIds: List<CopyId>): Int {
        added += id.value to copyIds.map { it.value }
        return addCount
    }

    override suspend fun removeAt(id: PlaylistId, position: Int) {
        removed += id.value to position
    }

    override suspend fun move(id: PlaylistId, from: Int, to: Int) {
        moved += Triple(id.value, from, to)
    }

    override fun observeAll(): Flow<List<UserPlaylist>> = lists

    override fun observe(id: PlaylistId): Flow<PlaylistDetail?> = detail

    override fun observeMeta(id: PlaylistId): Flow<UserPlaylist?> = detail.map { row ->
        row?.let { UserPlaylist(it.id, it.name, it.createdAtMs, it.updatedAtMs, it.entries.size) }
    }

    override fun pagedTracks(id: PlaylistId): Flow<PagingData<PlaylistTrack>> = detail.flatMapLatest { row ->
        val entries = row?.entries.orEmpty().let { all -> pageLimit?.let { all.take(it) } ?: all }
        Pager(config = LibraryPaging.config, pagingSourceFactory = { libraryListPagingSource(entries) }).flow
    }

    override suspend fun tracks(id: PlaylistId): List<PlaylistTrack> = detail.value?.entries.orEmpty()

    override suspend fun trackIds(id: PlaylistId): List<CopyId> =
        detail.value?.entries?.map { it.copyId }.orEmpty()

    override suspend fun importM3u(name: String, text: String): M3uImportResult {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) throw IllegalArgumentException("blank")
        imports += trimmed to text
        return importResult
    }

    override suspend fun exportM3u(id: PlaylistId): String = "#EXTM3U\n"
}

// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.library

import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import io.github.sirtypeofficial.nava.model.Page
import io.github.sirtypeofficial.nava.model.PageCursor
import kotlin.coroutines.cancellation.CancellationException

object LibraryPaging {
    const val PAGE_SIZE = 40
    const val PREFETCH_ROWS = 20

    val config: PagingConfig = PagingConfig(
        pageSize = PAGE_SIZE,
        prefetchDistance = PREFETCH_ROWS,
        enablePlaceholders = false,
        initialLoadSize = PAGE_SIZE,
        maxSize = PAGE_SIZE * 6,
    )
}

/**
 * Pages the existing offset cursor. Filters stay in [LibraryRepository.songs]
 * because they are applied in memory, not as a Room `PagingSource`.
 */
internal class LibraryCursorPagingSource<T : Any>(
    private val page: suspend (PageCursor?, Int) -> Page<T>,
) : PagingSource<Int, T>() {
    override fun getRefreshKey(state: PagingState<Int, T>): Int? {
        val anchor = state.anchorPosition ?: return null
        return (anchor - state.config.initialLoadSize / 2).coerceAtLeast(0)
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, T> {
        if (invalid) return LoadResult.Invalid()
        val offset = (params.key ?: 0).coerceAtLeast(0)
        return try {
            val cursor = if (offset == 0) null else PageCursor(offset.toString())
            val loaded = page(cursor, params.loadSize)
            if (invalid) return LoadResult.Invalid()
            LoadResult.Page(
                data = loaded.items,
                prevKey = if (offset == 0) null else (offset - params.loadSize).coerceAtLeast(0),
                nextKey = loaded.next?.value?.toIntOrNull(),
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            LoadResult.Error(error)
        }
    }
}

fun <T : Any> libraryListPagingSource(items: List<T>): PagingSource<Int, T> =
    LibraryCursorPagingSource { cursor, limit -> pageOf(items, cursor, limit) }

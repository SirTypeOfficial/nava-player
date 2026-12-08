// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.ui.library

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.sirtypeofficial.nava.designsystem.NavaTheme
import io.github.sirtypeofficial.nava.designsystem.ThemeMode
import io.github.sirtypeofficial.nava.designsystem.NavaAnimationIntensity
import io.github.sirtypeofficial.nava.designsystem.NavaDensity
import io.github.sirtypeofficial.nava.designsystem.NavaDesignStyle
import io.github.sirtypeofficial.nava.library.PinnedFolder
import io.github.sirtypeofficial.nava.library.PinnedFolderKind
import io.github.sirtypeofficial.nava.library.PinnedFolderRepository
import io.github.sirtypeofficial.nava.model.Album
import io.github.sirtypeofficial.nava.model.Artist
import io.github.sirtypeofficial.nava.model.LibraryRow
import io.github.sirtypeofficial.nava.settings.LibraryScanFilter
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "en", application = Application::class)
class LibraryFoldersPagingTest {
    @get:Rule
    val compose = createComposeRule()

    @Before
    fun setUp() {
        runCatching { stopKoin() }
        startKoin {
            modules(
                module {
                    single<PinnedFolderRepository> {
                        object : PinnedFolderRepository {
                            override fun observe() = flowOf(emptyList<PinnedFolder>())
                            override fun observeShown() = flowOf(emptyList<PinnedFolder>())
                            override suspend fun pin(key: String, kind: PinnedFolderKind, displayName: String) = Unit
                            override suspend fun unpin(key: String) = Unit
                            override suspend fun reorder(orderedKeys: List<String>) = Unit
                            override suspend fun isPinned(key: String) = false
                        }
                    }
                    single<SettingsRepository> {
                        object : SettingsRepository {
                            override val libraryScan = flowOf(LibraryScanFilter())
                            override suspend fun setLibraryScan(value: LibraryScanFilter) = Unit
                            override val hideDuplicates = flowOf(true)
                            override suspend fun setHideDuplicates(enabled: Boolean) = Unit
                            override val themeMode = flowOf(ThemeMode.Dark)
                            override suspend fun setThemeMode(mode: ThemeMode) = Unit
                            override val amoled = flowOf(false)
                            override suspend fun setAmoled(enabled: Boolean) = Unit
                            override val designStyle = flowOf(NavaDesignStyle.ImmersiveAudio)
                            override suspend fun setDesignStyle(style: NavaDesignStyle) = Unit
                            override val accentOverride = flowOf<Int?>(null)
                            override suspend fun setAccentOverride(argb: Int?) = Unit
                            override val density = flowOf(NavaDensity.Comfortable)
                            override suspend fun setDensity(density: NavaDensity) = Unit
                            override val animationIntensity = flowOf(NavaAnimationIntensity.DEFAULT)
                            override suspend fun setAnimationIntensity(intensity: Float) = Unit
                            override val artworkColors = flowOf(true)
                            override suspend fun setArtworkColors(enabled: Boolean) = Unit
                            override val artworkBlur = flowOf(0.6f)
                            override suspend fun setArtworkBlur(amount: Float) = Unit
                            override val reduceMotion = flowOf(io.github.sirtypeofficial.nava.settings.ReduceMotionMode.FollowSystem)
                            override suspend fun setReduceMotion(mode: io.github.sirtypeofficial.nava.settings.ReduceMotionMode) = Unit
                            override val cornerScale = flowOf(1.0f)
                            override suspend fun setCornerScale(scale: Float) = Unit
                            override val glassIntensity = flowOf(0.6f)
                            override suspend fun setGlassIntensity(amount: Float) = Unit
                            override val crashReportsEnabled = flowOf(false)
                            override suspend fun setCrashReportsEnabled(enabled: Boolean) = Unit
                            override val nextUpRule = flowOf("same_context")
                            override suspend fun setNextUpRule(value: String) = Unit
                            override val autoplay = flowOf(true)
                            override suspend fun setAutoplay(enabled: Boolean) = Unit
                            override val songSort = flowOf(io.github.sirtypeofficial.nava.settings.SongSort())
                            override suspend fun setSongSort(sort: io.github.sirtypeofficial.nava.settings.SongSort) = Unit
                            override val folderSort = flowOf(io.github.sirtypeofficial.nava.settings.FolderSort.NameAsc)
                            override suspend fun setFolderSort(sort: io.github.sirtypeofficial.nava.settings.FolderSort) = Unit
                            override val telegramChatIds = flowOf(emptySet<Long>())
                            override suspend fun setTelegramChatIds(ids: Set<Long>) = Unit
                            override val telegramSyncCursors = flowOf(emptyMap<Long, Long>())
                            override suspend fun setTelegramSyncCursor(chatId: Long, messageId: Long) = Unit
                            override suspend fun clearTelegramSyncCursor(chatId: Long) = Unit
                            override suspend fun clearTelegramLibraryState() = Unit
                            override val telegramHadSession = flowOf(false)
                            override suspend fun setTelegramHadSession(had: Boolean) = Unit
                            override val showTelegramSourcesPrompt = flowOf(true)
                            override suspend fun setShowTelegramSourcesPrompt(show: Boolean) = Unit
                            override val audioSettings = flowOf(io.github.sirtypeofficial.nava.settings.AudioSettings())
                            override suspend fun setAudioSettings(value: io.github.sirtypeofficial.nava.settings.AudioSettings) = Unit
                            override val pauseOnBecomingNoisy = flowOf(true)
                            override suspend fun setPauseOnBecomingNoisy(enabled: Boolean) = Unit
                            override val lyricsSource = flowOf(io.github.sirtypeofficial.nava.settings.LyricsSource.OfflineOnly)
                            override suspend fun setLyricsSource(source: io.github.sirtypeofficial.nava.settings.LyricsSource) = Unit
                            override val rowSwipe = flowOf(io.github.sirtypeofficial.nava.settings.RowSwipeSettings())
                            override suspend fun setRowSwipe(value: io.github.sirtypeofficial.nava.settings.RowSwipeSettings) = Unit
                            override val equalizerCatalog = flowOf(io.github.sirtypeofficial.nava.settings.EqualizerCatalog())
                            override suspend fun setEqualizerCatalog(value: io.github.sirtypeofficial.nava.settings.EqualizerCatalog) = Unit
                            override val searchHistory = flowOf(emptyList<String>())
                            override suspend fun rememberSearch(query: String) = Unit
                            override suspend fun removeSearch(query: String) = Unit
                            override suspend fun clearSearchHistory() = Unit
                            override suspend fun migrateSearchHistory() = Unit
                            override val sleepTimer = flowOf(io.github.sirtypeofficial.nava.settings.SleepTimerPreference())
                            override suspend fun setSleepTimer(value: io.github.sirtypeofficial.nava.settings.SleepTimerPreference) = Unit
                        }
                    }
                },
            )
        }
    }

    @After
    fun tearDown() {
        runCatching { stopKoin() }
    }

    @Test
    fun foldersTabShowsAPagedFolder() {
        compose.setContent {
            val songs = flowOf(PagingData.empty<LibraryRow>()).collectAsLazyPagingItems()
            val albums = flowOf(PagingData.empty<Album>()).collectAsLazyPagingItems()
            val artists = flowOf(PagingData.empty<Artist>()).collectAsLazyPagingItems()
            val folders = flowOf(
                PagingData.from(
                    listOf(
                        LibraryFolder(
                            path = "/Music/Night",
                            name = "Night Drive",
                            songCount = 2,
                            newestAddedMs = 1L,
                            covers = emptyList(),
                        ),
                    ),
                ),
            ).collectAsLazyPagingItems()
            NavaTheme {
                LibrarySectionScreen(
                    section = LibrarySection.Folders,
                    onBack = {},
                    onOpenSongs = {},
                    state = LibraryUiState(
                        access = AccessState.Ready,
                        loading = false,
                    ),
                    songs = songs,
                    albums = albums,
                    artists = artists,
                    onPlay = {},
                    onPlayNext = {},
                    onAddToQueue = {},
                    onPlayAll = {},
                    onSort = {},
                    onFolderSort = {},
                    onTelegramOnly = {},
                    onHideFolder = { _, _ -> },
                    folders = folders,
                    onFolder = {},
                    onHiddenItems = {},
                    onAlbum = {},
                    onArtist = {},
                    playlistContent = { _, _, _ -> },
                    onGrant = {},
                    onRetry = {},
                    onRescan = {},
                    onCancelScan = {},
                    foundSongs = emptyFlow(),
                    onSettings = {},
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Night Drive", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Songs").assertDoesNotExist()
        compose.onNodeWithText("Albums").assertDoesNotExist()
        compose.onNodeWithText("Artists").assertDoesNotExist()
        compose.onNodeWithText("Playlists").assertDoesNotExist()
    }
}

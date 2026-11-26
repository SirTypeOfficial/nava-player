// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.StrictMode
import android.os.SystemClock
import android.util.Log
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import io.github.sirtypeofficial.nava.ui.components.SongArtworkFetcher
import io.github.sirtypeofficial.nava.database.DatabaseStartup
import io.github.sirtypeofficial.nava.database.NavaDatabase
import io.github.sirtypeofficial.nava.database.databaseModule
import io.github.sirtypeofficial.nava.database.dispatchersModule
import io.github.sirtypeofficial.nava.database.openNavaDatabase
import io.github.sirtypeofficial.nava.diagnostics.DebugLog
import io.github.sirtypeofficial.nava.diagnostics.createCrashReporter
import io.github.sirtypeofficial.nava.diagnostics.crashReporterModule
import io.github.sirtypeofficial.nava.model.NavaDiagnostics
import io.github.sirtypeofficial.nava.library.FavoritesRepository
import io.github.sirtypeofficial.nava.library.PinnedFolderRepository
import io.github.sirtypeofficial.nava.library.dynamicShortcutSpecs
import io.github.sirtypeofficial.nava.library.LibraryRepository
import io.github.sirtypeofficial.nava.library.TelegramImportStore
import io.github.sirtypeofficial.nava.library.TelegramLogoutCleanup
import io.github.sirtypeofficial.nava.library.libraryModule
import io.github.sirtypeofficial.nava.ui.telegram.telegramSyncModule
import io.github.sirtypeofficial.nava.playback.playStatsModule
import io.github.sirtypeofficial.nava.local.MusicSource
import io.github.sirtypeofficial.nava.local.SyncReason
import io.github.sirtypeofficial.nava.local.platform.MediaStoreMusicSource
import io.github.sirtypeofficial.nava.local.platform.ShizukuAudioGate
import io.github.sirtypeofficial.nava.local.platform.localModule
import io.github.sirtypeofficial.nava.model.DefaultNavaDispatchers
import io.github.sirtypeofficial.nava.player.platform.AndroidPlayerController
import io.github.sirtypeofficial.nava.player.platform.PauseOnNoisy
import io.github.sirtypeofficial.nava.player.platform.PlayerStartup
import io.github.sirtypeofficial.nava.startup.FirstFrameGate
import io.github.sirtypeofficial.nava.startup.NavaPerf
import io.github.sirtypeofficial.nava.startup.firstFrameModule
import io.github.sirtypeofficial.nava.startup.installFirstFrameHook
import io.github.sirtypeofficial.nava.player.platform.TelegramPlaybackIndex
import io.github.sirtypeofficial.nava.player.platform.playerModule
import io.github.sirtypeofficial.nava.widget.widgetModule
import io.github.sirtypeofficial.nava.shortcuts.HomeScreenShortcuts
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import io.github.sirtypeofficial.nava.settings.SettingsRepository
import io.github.sirtypeofficial.nava.settings.settingsModule
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import io.github.sirtypeofficial.nava.telegram.platform.TelegramCredentialStore
import io.github.sirtypeofficial.nava.telegram.platform.telegramModule
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.runCatching
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.dsl.module

class NavaApplication : Application(), SingletonImageLoader.Factory {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(SongArtworkFetcher.Factory()) }
            .build()

    override fun onCreate() {
        super.onCreate()
        val debugLog = DebugLog(
            File(applicationInfo.dataDir, "files/debug-log.txt"),
            loadOnCaller = false,
        )
        installDebugLog(debugLog)
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (debuggable) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyLog()
                    .build(),
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedClosableObjects()
                    .penaltyLog()
                    .build(),
            )
            NavaPerf.enable(clock = SystemClock::elapsedRealtime) { line -> Log.i("NavaPerf", line) }
            NavaPerf.markStart()
        }
        val crashReporter = createCrashReporter(this)
        val dispatchers = DefaultNavaDispatchers()
        val koin = startKoin {
            modules(
                module { single { debugLog } },
                crashReporterModule(crashReporter),
                dispatchersModule(dispatchers),
                databaseModule { openNavaDatabase(this@NavaApplication, dispatchers.io) },
                settingsModule(this@NavaApplication),
                libraryModule(),
                playStatsModule(),
                localModule(this@NavaApplication),
                playerModule(this@NavaApplication),
                widgetModule(this@NavaApplication),
                telegramModule(this@NavaApplication, BuildConfig.VERSION_NAME),
                telegramSyncModule(),
                firstFrameModule(),
            )
        }.koin
        val startup = DatabaseStartup(dispatchers.io) {
            koin.get<NavaDatabase>()
            val settings = koin.get<SettingsRepository>()
            val credentials = koin.get<TelegramCredentialStore>()
            PauseOnNoisy.enabled.set(settings.pauseOnBecomingNoisy.first())
            runCatching {
                ShizukuAudioGate.install(
                    context = this@NavaApplication,
                    onBecameConnected = {
                        applicationScope.launch(dispatchers.io) {
                            runCatching { koin.get<MusicSource>().sync(SyncReason.ColdStart) }
                        }
                    },
                    onBinderDead = {
                        applicationScope.launch(dispatchers.main) {
                            runCatching { koin.get<AndroidPlayerController>().skipUnavailable() }
                        }
                    },
                )
            }
            (koin.get<MusicSource>() as MediaStoreMusicSource).start()
            val playback = koin.get<TelegramPlaybackIndex>()
            val library = koin.get<LibraryRepository>()
            playback.rememberAll(library.telegramFileIds())
            playback.rememberLinks(library.telegramLocalLinks())
            applicationScope.launch(dispatchers.io) {
                koin.get<MusicSource>().changes().collect {
                    playback.rememberLinks(library.telegramLocalLinks())
                }
            }
            val telegram = koin.get<TelegramClient>()
            // TDLib sign-in is temporarily hidden for 0.8.1+. Do not delete this startup.
            // Music already on the phone from Telegram apps does not need a session.
            if (telegramClientMayStart(credentials.hasCredentials(), settings.telegramHadSession.first())) {
                telegram.ensureStarted()
            }
            // Logout cleanup is part of the parked sign-in session. Do not delete it.
            if (ENABLE_TELEGRAM_SIGN_IN) {
                TelegramLogoutCleanup(
                    auth = telegram.authState,
                    library = koin.get(),
                    favorites = koin.get<FavoritesRepository>(),
                    store = koin.get<TelegramImportStore>(),
                    onCleared = { koin.get<TelegramPlaybackIndex>().clear() },
                    scope = applicationScope,
                    hadSession = { settings.telegramHadSession.first() },
                    setHadSession = { had -> settings.setTelegramHadSession(had) },
                    credentialsStored = { credentials.hasCredentials() },
                ).start()
            }
        }
        installFirstFrameHook {
            NavaPerf.firstFrame()
            koin.get<FirstFrameGate>().markDrawn()
            koin.get<PlayerStartup>().start()
            startup.warmUp(applicationScope)
            applicationScope.launch {
                koin.get<SettingsRepository>().crashReportsEnabled.collect { enabled ->
                    crashReporter.setCollectionEnabled(enabled)
                }
            }
            applicationScope.launch(dispatchers.io) {
                koin.get<SettingsRepository>().pauseOnBecomingNoisy.collect { enabled ->
                    PauseOnNoisy.enabled.set(enabled)
                }
            }
            applicationScope.launch(dispatchers.io) {
                runCatching { GlobalContext.get().get<LibraryRepository>().observeSongs().first() }
            }
            applicationScope.launch(dispatchers.io) {
                runCatching {
                    val shortcuts = HomeScreenShortcuts(this@NavaApplication)
                    koin.get<PinnedFolderRepository>().observeShown()
                        .distinctUntilChanged { previous, next ->
                            previous.size == next.size && previous.zip(next).all { (left, right) ->
                                left.key == right.key &&
                                    left.displayName == right.displayName &&
                                    left.albumIds == right.albumIds
                            }
                        }
                        .collect { pins ->
                            runCatching { shortcuts.publish(dynamicShortcutSpecs(pins)) }
                        }
                }
            }
        }
    }
}

/** One process-wide log: every module's diagnostics, plus a crash line written before the previous handler. */
internal fun installDebugLog(debugLog: DebugLog) {
    NavaDiagnostics.sink = { level, code, message ->
        if (level == 'W') debugLog.warn(code, message) else debugLog.error(code, message)
    }
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, error ->
        runCatching { debugLog.crash("CRS01", error) }
        previous?.uncaughtException(thread, error)
    }
}

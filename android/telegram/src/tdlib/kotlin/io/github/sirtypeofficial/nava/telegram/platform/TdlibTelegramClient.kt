// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Nava contributors

package io.github.sirtypeofficial.nava.telegram.platform

import android.content.Context
import android.os.Build
import android.util.Log
import io.github.sirtypeofficial.nava.telegram.AuthErrorType
import io.github.sirtypeofficial.nava.telegram.AuthFailure
import io.github.sirtypeofficial.nava.telegram.AuthSignal
import io.github.sirtypeofficial.nava.telegram.AuthState
import io.github.sirtypeofficial.nava.telegram.DownloadProgress
import io.github.sirtypeofficial.nava.telegram.TelegramAudio
import io.github.sirtypeofficial.nava.telegram.TelegramAudioPage
import io.github.sirtypeofficial.nava.telegram.TelegramChat
import io.github.sirtypeofficial.nava.telegram.TelegramClient
import io.github.sirtypeofficial.nava.telegram.TelegramRequestException
import io.github.sirtypeofficial.nava.telegram.classifyTdlibError
import io.github.sirtypeofficial.nava.telegram.logAuth
import io.github.sirtypeofficial.nava.telegram.mergeTelegramAudioPage
import io.github.sirtypeofficial.nava.telegram.mergeTelegramChats
import io.github.sirtypeofficial.nava.telegram.reduceAuth
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.suspendCancellableCoroutine
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class TdlibTelegramClient(
    private val appContext: Context,
    private val credentials: TelegramCredentialStore,
    private val applicationVersion: String,
) : TelegramClient {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val incoming = Channel<TdApi.Object>(Channel.BUFFERED)
    private val fanout = MutableSharedFlow<TdApi.Object>(extraBufferCapacity = 64)
    private val auth = MutableStateFlow<AuthState>(AuthState.NeedsCredentials)
    private var nativeClient: Client? = null
    private var parametersNeeded = false
    private var logoutRequested = false
    private val startLock = Any()
    private var started = false
    private var updatesStarted = false

    override val authState: StateFlow<AuthState> = auth.asStateFlow()

    override suspend fun ensureStarted() {
        start()
    }

    override suspend fun setCredentials(apiId: Int, apiHash: String) {
        start()
        credentials.save(apiId, apiHash)
        if (parametersNeeded) {
            try {
                applyParameters()
            } catch (error: TelegramRequestException) {
                publish(AuthSignal.Failed(AuthFailure(error.type, error.retryAfterSeconds)))
            }
        }
    }

    override suspend fun submitPhone(phone: String) {
        start()
        try {
            send(TdApi.SetAuthenticationPhoneNumber(phone, null), TdApi.Ok::class.java)
        } catch (error: TelegramRequestException) {
            publish(AuthSignal.Failed(AuthFailure(error.type, error.retryAfterSeconds)))
        }
    }

    override suspend fun requestQrCodeAuthentication() {
        start()
        try {
            send(TdApi.RequestQrCodeAuthentication(longArrayOf()), TdApi.Ok::class.java)
        } catch (error: TelegramRequestException) {
            publish(AuthSignal.Failed(AuthFailure(error.type, error.retryAfterSeconds)))
        }
    }

    override suspend fun submitCode(code: String) {
        start()
        try {
            send(TdApi.CheckAuthenticationCode(code), TdApi.Ok::class.java)
        } catch (error: TelegramRequestException) {
            publish(AuthSignal.Failed(AuthFailure(error.type, error.retryAfterSeconds)))
        }
    }

    override suspend fun submitPassword(password: String) {
        start()
        try {
            send(TdApi.CheckAuthenticationPassword(password), TdApi.Ok::class.java)
        } catch (error: TelegramRequestException) {
            publish(AuthSignal.Failed(AuthFailure(error.type, error.retryAfterSeconds)))
        }
    }

    override suspend fun logOut() {
        start()
        logoutRequested = true
        try {
            send(TdApi.LogOut(), TdApi.Ok::class.java)
        } catch (error: TelegramRequestException) {
            logoutRequested = false
            publish(AuthSignal.Failed(AuthFailure(error.type, error.retryAfterSeconds)))
        }
    }

    override suspend fun chats(): List<TelegramChat> = withContext(Dispatchers.IO) {
        start()
        val ids = LinkedHashSet<Long>()
        for (list in listOf(TdApi.ChatListMain(), TdApi.ChatListArchive())) {
            loadChatsUntilSettled(list)
            val page = send(TdApi.GetChats(list, CHAT_LIMIT), TdApi.Chats::class.java).chatIds
            page?.forEach { ids.add(it) }
        }
        val loaded = ids.map { id ->
            val chat = send(TdApi.GetChat(id), TdApi.Chat::class.java)
            TelegramChat(id = chat.id, title = chat.title.orEmpty(), kind = chat.type.toKind())
        }
        mergeTelegramChats(listOf(loaded))
    }

    override suspend fun prepareChat(chatId: Long) {
        start()
        withContext(Dispatchers.IO) {
            ensureChat(chatId)
            send(TdApi.OpenChat(chatId), TdApi.Ok::class.java)
        }
    }

    override suspend fun releaseChat(chatId: Long) {
        if (!started) return
        withContext(Dispatchers.IO) {
            runCatching { send(TdApi.CloseChat(chatId), TdApi.Ok::class.java) }
        }
    }

    override suspend fun audioMessages(chatId: Long, fromMessageId: Long, limit: Int): List<TelegramAudio> =
        audioPage(chatId, fromMessageId, limit).messages

    override suspend fun audioPage(chatId: Long, fromMessageId: Long, limit: Int): TelegramAudioPage {
        start()
        val capped = limit.coerceIn(1, 100)
        return withContext(Dispatchers.IO) {
            val chat = ensureChat(chatId)
            val primary = searchTopic(chatId, null, fromMessageId, capped)
            if (primary.messages.isNotEmpty()) return@withContext primary
            val topics = forumTopicIds(chat, chatId)
            if (topics.isEmpty()) return@withContext primary
            val pages = topics.map { topic ->
                searchTopic(chatId, TdApi.MessageTopicForum(topic), fromMessageId, capped)
            }
            mergeTopicPages(pages, capped)
        }
    }

    override suspend fun downloadedPrefixSize(fileId: Int, offset: Long): Long {
        start()
        return send(
            TdApi.GetFileDownloadedPrefixSize(fileId, offset),
            TdApi.FileDownloadedPrefixSize::class.java,
        ).size
    }

    override suspend fun completedLocalPath(fileId: Int): String? {
        start()
        val file = send(TdApi.GetFile(fileId), TdApi.File::class.java)
        val local = file.local ?: return null
        if (!local.isDownloadingCompleted) return null
        return local.path?.takeIf { it.isNotBlank() }
    }

    override fun downloadFile(fileId: Int, priority: Int, offset: Long, limit: Long): Flow<DownloadProgress> =
        kotlinx.coroutines.flow.callbackFlow {
            start()
            val updates = launch {
                fanout.collect { update ->
                    val fileUpdate = update as? TdApi.UpdateFile ?: return@collect
                    if (fileUpdate.file.id != fileId) return@collect
                    val progress = fileUpdate.file.toProgress()
                    trySend(progress)
                    if (progress.completed) close()
                }
            }
            try {
                val file = send(
                    TdApi.DownloadFile(fileId, priority, offset, limit, false),
                    TdApi.File::class.java,
                )
                val progress = file.toProgress()
                trySend(progress)
                if (progress.completed) close()
            } catch (error: TelegramRequestException) {
                close(error)
            }
            awaitClose {
                updates.cancel()
                scope.launch {
                    runCatching { send(TdApi.CancelDownloadFile(fileId, false), TdApi.Ok::class.java) }
                }
            }
        }

    private fun start() {
        synchronized(startLock) {
            if (started) return
            try {
                if (!TdLibNative.prepare()) {
                    Log.w(TAG, "tdlib native library is unavailable for this device ABI")
                    auth.value = AuthState.Unavailable
                    return
                }
                val level = if (BuildConfig.DEBUG) 2 else 1
                Client.execute(TdApi.SetLogVerbosityLevel(level))
                openClient()
                if (!updatesStarted) {
                    updatesStarted = true
                    scope.launch {
                        for (update in incoming) {
                            fanout.emit(update)
                            if (update is TdApi.UpdateAuthorizationState) {
                                handleAuth(update.authorizationState)
                            }
                        }
                    }
                }
                started = true
            } catch (error: Throwable) {
                Log.e(TAG, "tdlib client: ${error.javaClass.simpleName}")
                auth.value = AuthState.Error(AuthErrorType.Unknown)
            }
        }
    }

    private fun openClient() {
        if (!TdLibNative.prepare()) return
        val updates = Client.ResultHandler { update -> incoming.trySend(update) }
        val errors = Client.ExceptionHandler { error ->
            Log.w(TAG, "tdlib callback: ${error.javaClass.simpleName}")
        }
        nativeClient = Client.create(updates, errors, errors)
    }

    private fun handleAuth(state: TdApi.AuthorizationState) {
        when (state) {
            is TdApi.AuthorizationStateWaitTdlibParameters -> {
                parametersNeeded = true
                if (credentials.load() != null) {
                    scope.launch {
                        try {
                            applyParameters()
                        } catch (error: TelegramRequestException) {
                            publish(AuthSignal.Failed(AuthFailure(error.type, error.retryAfterSeconds)))
                        }
                    }
                } else {
                    publish(AuthSignal.ParametersNeeded)
                }
            }
            is TdApi.AuthorizationStateWaitPhoneNumber -> {
                parametersNeeded = false
                publish(AuthSignal.Phone)
            }
            is TdApi.AuthorizationStateWaitOtherDeviceConfirmation -> {
                parametersNeeded = false
                publish(AuthSignal.OtherDevice(state.link.orEmpty()))
            }
            is TdApi.AuthorizationStateWaitCode -> publish(AuthSignal.Code(state.codeInfo.toCodeInfo()))
            is TdApi.AuthorizationStateWaitPassword -> publish(AuthSignal.Password(state.passwordHint.orEmpty()))
            is TdApi.AuthorizationStateReady -> publish(AuthSignal.Ready)
            is TdApi.AuthorizationStateLoggingOut -> publish(AuthSignal.LoggingOut)
            is TdApi.AuthorizationStateClosed -> {
                publish(AuthSignal.Closed)
                if (logoutRequested) {
                    logoutRequested = false
                    scope.launch {
                        deleteOwnedDir(databaseDir())
                        deleteOwnedDir(filesDir())
                        openClient()
                    }
                }
            }
            is TdApi.AuthorizationStateWaitRegistration -> publish(AuthSignal.Registration)
            is TdApi.AuthorizationStateClosing -> Unit
            else -> publish(AuthSignal.Failed(AuthFailure(AuthErrorType.Unsupported)))
        }
    }

    private suspend fun applyParameters() {
        val stored = credentials.load() ?: return
        val parameters = TdApi.SetTdlibParameters()
        parameters.useTestDc = false
        parameters.databaseDirectory = databaseDir().absolutePath
        parameters.filesDirectory = filesDir().absolutePath
        parameters.databaseEncryptionKey = credentials.databaseKey()
        parameters.useFileDatabase = true
        parameters.useChatInfoDatabase = true
        parameters.useMessageDatabase = true
        parameters.useSecretChats = false
        parameters.apiId = stored.apiId
        parameters.apiHash = stored.apiHash
        parameters.systemLanguageCode = Locale.getDefault().toLanguageTag().ifBlank { "en" }
        parameters.deviceModel = listOf(Build.MANUFACTURER, Build.MODEL)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { "Android" }
        parameters.systemVersion = Build.VERSION.RELEASE.orEmpty()
        parameters.applicationVersion = applicationVersion.ifBlank { "0.0.0" }
        send(parameters, TdApi.Ok::class.java)
        parametersNeeded = false
    }

    private fun publish(signal: AuthSignal) {
        logAuth({ line -> Log.d(TAG, line) }, signal)
        auth.value = reduceAuth(auth.value, signal)
    }

    private suspend fun <T : TdApi.Object> send(query: TdApi.Function<T>, type: Class<T>): T =
        suspendCancellableCoroutine { continuation ->
            val current = nativeClient
            if (current == null) {
                continuation.resumeWithException(TelegramRequestException(AuthErrorType.Unknown))
                return@suspendCancellableCoroutine
            }
            current.send(
                query,
                handler@{ result ->
                    if (!continuation.isActive) return@handler
                    when {
                        result is TdApi.Error -> {
                            val failure = if (result.code == 406) {
                                AuthFailure(AuthErrorType.Unknown)
                            } else {
                                classifyTdlibError(result.code, result.message ?: "")
                            }
                            continuation.resumeWithException(
                                TelegramRequestException(failure.type, failure.retryAfterSeconds, result.code),
                            )
                        }
                        type.isInstance(result) -> continuation.resume(type.cast(result))
                        else -> continuation.resumeWithException(TelegramRequestException(AuthErrorType.Unknown))
                    }
                },
                { _ ->
                    if (continuation.isActive) {
                        continuation.resumeWithException(TelegramRequestException(AuthErrorType.Unknown))
                    }
                },
            )
        }

    private suspend fun loadChatsUntilSettled(list: TdApi.ChatList) {
        var guard = 0
        while (guard++ < CHAT_LOAD_GUARD) {
            try {
                send(TdApi.LoadChats(list, CHAT_PAGE), TdApi.Ok::class.java)
            } catch (error: TelegramRequestException) {
                if (error.code == NOT_FOUND) return
                throw error
            }
        }
    }

    private suspend fun ensureChat(chatId: Long): TdApi.Chat {
        try {
            return send(TdApi.GetChat(chatId), TdApi.Chat::class.java)
        } catch (error: TelegramRequestException) {
            if (error.code != NOT_FOUND) throw error
        }
        loadChatsUntilSettled(TdApi.ChatListMain())
        return send(TdApi.GetChat(chatId), TdApi.Chat::class.java)
    }

    private suspend fun forumTopicIds(chat: TdApi.Chat, chatId: Long): List<Int> {
        val type = chat.type as? TdApi.ChatTypeSupergroup ?: return emptyList()
        val group = try {
            send(TdApi.GetSupergroup(type.supergroupId), TdApi.Supergroup::class.java)
        } catch (error: TelegramRequestException) {
            if (error.type == AuthErrorType.FloodWait) throw error
            return emptyList()
        }
        if (!group.isForum) return emptyList()
        val found = send(
            TdApi.GetForumTopics(chatId, "", 0, 0L, 0, 100),
            TdApi.ForumTopics::class.java,
        )
        return found.topics.orEmpty().mapNotNull { it?.info?.forumTopicId }
    }

    private suspend fun searchTopic(
        chatId: Long,
        topic: TdApi.MessageTopic?,
        fromMessageId: Long,
        limit: Int,
    ): TelegramAudioPage {
        val audio = foundMessages(chatId, topic, fromMessageId, limit, TdApi.SearchMessagesFilterAudio())
        val documents = foundMessages(chatId, topic, fromMessageId, limit, TdApi.SearchMessagesFilterDocument())
        val messages = mergeTelegramAudioPage(
            audio.messages.orEmpty().mapNotNull { it?.toAudioOrNull() },
            documents.messages.orEmpty().mapNotNull { it?.toAudioOrNull() },
        )
        val next = when {
            messages.isEmpty() -> 0L
            audio.nextFromMessageId != 0L -> audio.nextFromMessageId
            else -> messages.minOf { it.messageId }
        }
        return TelegramAudioPage(
            messages = messages,
            totalCount = audio.totalCount,
            nextFromMessageId = next,
        )
    }

    private fun mergeTopicPages(pages: List<TelegramAudioPage>, limit: Int): TelegramAudioPage {
        val messages = pages.flatMap { it.messages }
            .distinctBy { it.messageId }
            .sortedByDescending { it.messageId }
            .take(limit)
        val knownTotals = pages.map { it.totalCount }.filter { it >= 0 }
        val total = if (knownTotals.isEmpty()) -1 else knownTotals.sum()
        val next = when {
            messages.isEmpty() -> 0L
            pages.any { it.nextFromMessageId != 0L } -> messages.minOf { it.messageId }
            else -> 0L
        }
        return TelegramAudioPage(messages, total, next)
    }

    private suspend fun foundMessages(
        chatId: Long,
        topic: TdApi.MessageTopic?,
        fromMessageId: Long,
        limit: Int,
        filter: TdApi.SearchMessagesFilter,
    ): TdApi.FoundChatMessages = send(
        TdApi.SearchChatMessages(chatId, topic, "", null, fromMessageId, 0, limit, filter),
        TdApi.FoundChatMessages::class.java,
    )

    private fun databaseDir(): File = File(appContext.noBackupFilesDir, "tdlib").apply { mkdirs() }

    private fun filesDir(): File = File(appContext.cacheDir, "tdlib-files").apply { mkdirs() }

    private fun deleteOwnedDir(root: File) {
        if (root.name != "tdlib" && root.name != "tdlib-files") return
        if (!root.exists()) return
        root.walkBottomUp().forEach { it.delete() }
    }

    private companion object {
        const val TAG = "NavaTelegram"
        const val CHAT_PAGE = 100
        const val CHAT_LIMIT = 10_000
        const val CHAT_LOAD_GUARD = 1_000
        const val NOT_FOUND = 404
    }
}

/**
 * Touches [Client] once, on one thread. That class loads `libtdjni` in its static initializer
 * and swallows [UnsatisfiedLinkError], so a missing ABI still initializes the class.
 * A second [System.loadLibrary] races that initializer and Android reports a recursive load.
 * A native call is the probe: failure means Telegram stays unavailable and local playback continues.
 */
internal object TdLibNative {
    private val gate = Any()

    @Volatile
    private var ready = false

    @Volatile
    private var unavailable = false

    fun prepare(): Boolean {
        if (unavailable) return false
        if (ready) return true
        synchronized(gate) {
            if (unavailable) return false
            if (ready) return true
            val loaded = tdlibNativeCallSucceeded {
                Class.forName("org.drinkless.tdlib.Client")
                Client.execute(TdApi.SetLogVerbosityLevel(1))
            }
            if (loaded) {
                ready = true
            } else {
                unavailable = true
            }
            return loaded
        }
    }
}

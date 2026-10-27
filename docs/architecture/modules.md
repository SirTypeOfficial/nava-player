# Modules and public interfaces

Package root: `io.github.sirtypeofficial.nava`. Each Gradle module appends its name, for example `...nava.library` and `...nava.player`. Android app package is the root itself.

Signatures below are the contract. Implementations may add internal types. They may not change these names or the semantics in the algorithm specs. Phase tags: **P0** skeleton, **P1** MVP, **P2** Phase 2, **P3** Phase 3.

All of these types live in `commonMain` unless the paragraph says otherwise.

## :shared:model

Depends on nothing inside the repo. Kotlin stdlib and kotlinx.serialization only.

```kotlin
@JvmInline value class CopyId(val value: String)
@JvmInline value class ClusterId(val value: String)
@JvmInline value class AccountId(val value: String)
@JvmInline value class AlbumId(val value: String)
@JvmInline value class ArtistId(val value: String)
@JvmInline value class PlaylistId(val value: String)

object AccountIds {
    val device: AccountId = AccountId("device")
    val demo: AccountId = AccountId("demo")
}

enum class SourceKind { Telegram, MediaStore, Saf }
enum class AudioCodec { Mp3, Aac, Flac, Alac, Opus, Vorbis, Wav, Aiff, Unknown }

data class TrackCopy(
    val id: CopyId,
    val source: SourceKind,
    val accountScope: AccountId,
    val title: String,
    val artists: List<String>,
    val album: String?,
    val durationMs: Long,
    val bitrateBps: Int?,
    val codec: AudioCodec,
    val lossless: Boolean,
    val sizeBytes: Long?,
    val artwork: ArtworkRef?,
    val clusterId: ClusterId?,
    val addedAtEpochMs: Long,
)

data class ArtworkRef(val key: String, val stage: ArtworkStage)
enum class ArtworkStage { None, Thumbnail, Embedded, Remote }

sealed interface TrackLocator {
    data class Telegram(
        val accountId: AccountId,
        val chatId: Long,
        val messageId: Long,
        val remoteUniqueId: String,
        val remoteFileId: String,
        val fileName: String?,
        val mime: String?,
        val messageEpochSec: Long,
    ) : TrackLocator

    data class MediaStore(
        val volumeName: String,
        val mediaStoreId: Long,
        val displayPath: String,
        val sizeBytes: Long,
        val mtimeEpochMs: Long,
    ) : TrackLocator

    data class Saf(
        val documentUri: String,
        val displayPath: String,
        val sizeBytes: Long,
        val mtimeEpochMs: Long,
    ) : TrackLocator
}

data class LibraryRow(
    val copy: TrackCopy,
    val locatorSummary: String,
    val clusterSize: Int,
    val isPreferred: Boolean,
)

data class Album(
    val id: AlbumId,
    val title: String,
    val artistName: String?,
    val year: Int?,
    val artwork: ArtworkRef?,
    val trackCount: Int,
)

data class Artist(
    val id: ArtistId,
    val name: String,
    val albumCount: Int,
    val trackCount: Int,
)

data class PageCursor(val value: String)

data class Page<T>(val items: List<T>, val next: PageCursor?)

enum class SourceFilter { All, Telegram, OnDevice, Downloaded }
```

`OnDevice` means MediaStore or SAF. `Downloaded` means a Telegram copy whose file is complete, or any local copy.

Identity rules:

- Telegram `CopyId` is `tg:{accountId}:{chatId}:{messageId}`.
- MediaStore `CopyId` is `ms:{volumeName}:{mediaStoreId}`.
- SAF `CopyId` is `saf:{lowercase hex sha256 of the document URI string}`.
- `remoteUniqueId` is never a `CopyId`.

## :shared:local — MusicSource and tags

```kotlin
enum class SyncReason { ColdStart, UserRefresh, Observer, AfterPermission }

data class SyncReport(
    val upserted: Int,
    val removed: Int,
    val failed: Int,
)

enum class SourceAvailability { Available, PermissionMissing, Empty, Failed }

interface MusicSource {
    val kind: SourceKind
    val availability: StateFlow<SourceAvailability>
    suspend fun sync(reason: SyncReason): SyncReport
    fun changes(): Flow<Unit>
}

data class AudioTags(
    val title: String?,
    val artist: String?,
    val albumArtist: String?,
    val album: String?,
    val trackNumber: Int?,
    val discNumber: Int?,
    val year: Int?,
    val genre: String?,
    val durationMs: Long?,
    val bitrateBps: Int?,
    val codec: AudioCodec,
    val artworkBytes: ByteArray?,
    val hasEmbeddedLyrics: Boolean,
)

interface TagReader {
    suspend fun read(locator: TrackLocator): AudioTags?
}
```

`MusicSource` is the common seam. Telegram's source is implemented by `:shared:library` on top of `TelegramClient` (imported chats only). The local source is implemented in `:android:local` (MediaStore + SAF). UI code does not call `MusicSource`. It calls `LibraryRepository`.

`TagReader` Android actual: `MediaMetadataRetriever` (ADR-0010). A locator the retriever cannot open returns tags with only the fields MediaStore already had, not `null`, when MediaStore has a row. `null` means the file is unreadable.

## :shared:telegram:api — TelegramClient

```kotlin
sealed interface AuthState {
    data object Unconfigured : AuthState
    data object WaitPhone : AuthState
    data class WaitCode(val phoneMasked: String, val codeLength: Int?) : AuthState
    data class WaitPassword(val hint: String?) : AuthState
    data class WaitQr(val link: String) : AuthState
    data object Ready : AuthState
    data object LoggingOut : AuthState
    data object Closed : AuthState
}

enum class ConnectionState { Connecting, Online, Updating, Offline }

data class TelegramUser(val accountId: AccountId, val displayName: String)

data class TelegramChat(
    val chatId: Long,
    val title: String,
    val type: TelegramChatType,
    val imported: Boolean,
)

enum class TelegramChatType { Channel, Group, Private, Bot, Other }

data class ChatAudioPage(
    val copies: List<ParsedTelegramAudio>,
    val nextFromMessageId: Long?,
)

data class ParsedTelegramAudio(
    val chatId: Long,
    val messageId: Long,
    val remoteUniqueId: String,
    val remoteFileId: String,
    val durationMs: Long,
    val mime: String?,
    val fileName: String?,
    val caption: String?,
    val tdlibTitle: String?,
    val tdlibPerformer: String?,
    val messageEpochSec: Long,
    val thumbnailFileId: Int?,
)

data class FileDownloadRequest(
    val fileId: Int,
    val remoteFileId: String,
    val priority: Int,
    val offset: Long,
    val limit: Int,
)

sealed interface FileDownloadUpdate {
    data class Progress(val downloadedBytes: Long, val totalBytes: Long?) : FileDownloadUpdate
    data class LocalPath(val path: String, val downloadedBytes: Long, val complete: Boolean) : FileDownloadUpdate
    data class Failed(val error: NavaError) : FileDownloadUpdate
}

interface TelegramClient {
    val authState: StateFlow<AuthState>
    val connection: StateFlow<ConnectionState>

    suspend fun start(credentials: TelegramCredentials)
    suspend fun submitPhone(phoneE164: String)
    suspend fun submitCode(code: String)
    suspend fun submitPassword(password: String)
    suspend fun startQr(): AuthState
    suspend fun logOut()
    suspend fun close()

    suspend fun currentUser(): TelegramUser
    suspend fun loadChats(limit: Int): List<TelegramChat>
    suspend fun searchChatAudio(chatId: Long, fromMessageId: Long, limit: Int): ChatAudioPage
    suspend fun searchGlobalAudio(query: String, offset: String, limit: Int): ChatAudioPage

    fun download(request: FileDownloadRequest): Flow<FileDownloadUpdate>
    suspend fun cancelDownload(fileId: Int)
    suspend fun readPrefix(path: String, offset: Long, length: Int): ByteArray
    suspend fun resolveRemote(remoteFileId: String): FileDownloadUpdate
}

data class TelegramCredentials(val apiId: Int, val apiHash: String)
```

`searchGlobalAudio` is implemented in Phase 2. The method is on the interface in Phase 1 and the mock returns an empty page. The real client may throw `NavaError.NotAvailable("global-search")` until that ticket. Do not call it from Phase 1 UI.

Auth mapping from TDLib:

| TDLib authorization state | `AuthState` |
|---|---|
| `waitTdlibParameters` / `waitEncryptionKey` | handled inside `start`, not shown |
| `waitPhoneNumber` | `WaitPhone` |
| `waitCode` | `WaitCode` |
| `waitPassword` | `WaitPassword` |
| `waitOtherDeviceConfirmation` | `WaitQr` |
| `ready` | `Ready` |
| `loggingOut` | `LoggingOut` |
| `closing` / `closed` | `Closed` |
| `waitRegistration` | `NavaError.Auth.RegistrationNotSupported`, stay on `WaitPhone` |

MVP methods used: `setTdlibParameters`, `checkDatabaseEncryptionKey`, `setAuthenticationPhoneNumber`, `checkAuthenticationCode`, `checkAuthenticationPassword`, `requestQrCodeAuthentication`, `logOut`, `close`, `getMe`, `loadChats`, `getChats`, `searchChatMessages` with `searchMessagesFilterAudio`, `downloadFile`, `cancelDownloadFile`, `getFile`, `getRemoteFile`, `getFileDownloadedPrefixSize`. No `sendMessage`.

Parameters: `useMessageDatabase`, `useFileDatabase`, and `useChatInfoDatabase` are true. `useSecretChats` is false. `systemLanguageCode` follows the app language. `databaseDirectory` is the per-account path in [`caching-and-storage.md`](caching-and-storage.md).

## :shared:telegram:mock

`MockTelegramClient` implements `TelegramClient`. Phone `+15550100` or the explicit demo flag marks the account `AccountIds.demo`. It returns six CC0 clips with stable ids, two of them sharing a `remoteUniqueId`, and one pair that is an L3 title match. No socket is opened. Clips are generated tones or tiny bundled assets checked in by P1-04, licensed CC0, credited in NOTICE.

## :shared:library — LibraryRepository

```kotlin
data class LibraryQuery(
    val filter: SourceFilter = SourceFilter.All,
    val chatId: Long? = null,
    val folderPrefix: String? = null,
    val text: String? = null,
    val hideDuplicates: Boolean = false,
)

data class LibrarySummary(
    val copyCount: Int,
    val visibleCount: Int,
    val clusterCount: Int,
    val telegramCount: Int,
    val localCount: Int,
)

data class AlbumDetails(val album: Album, val tracks: List<LibraryRow>)
data class ArtistDetails(
    val artist: Artist,
    val albums: List<Album>,
    val tracks: List<LibraryRow>,
)

interface LibraryRepository {
    fun observeSummary(): Flow<LibrarySummary>
    suspend fun songs(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<LibraryRow>
    suspend fun albums(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<Album>
    suspend fun artists(query: LibraryQuery, cursor: PageCursor?, limit: Int): Page<Artist>
    suspend fun album(id: AlbumId): AlbumDetails?
    suspend fun artist(id: ArtistId): ArtistDetails?
    suspend fun copiesInCluster(id: ClusterId): List<TrackCopy>
    fun observeCopy(id: CopyId): Flow<TrackCopy?>
    suspend fun setImportedChats(accountId: AccountId, chatIds: Set<Long>)
    suspend fun syncAll(reason: SyncReason): SyncReport
    suspend fun setManualPreferred(clusterId: ClusterId, copyId: CopyId)
    suspend fun clearManualPreferred(clusterId: ClusterId)
    suspend fun markNotDuplicates(a: CopyId, b: CopyId)
}
```

`songs` applies hide using `DuplicateEngine.applyHide` when `query.hideDuplicates` is true. The default query copies `SettingsStore`'s current toggle. Page size default is 100. Sort for songs is title, then artist, then `CopyId`, all in the folded form from the search normalizer, with a locale-independent comparator. User-facing sort options beyond that are Phase 2.

Merge and ingest call [`../algorithms/library-merge.md`](../algorithms/library-merge.md) and [`../algorithms/telegram-metadata.md`](../algorithms/telegram-metadata.md).

## :shared:dedup — DuplicateEngine

```kotlin
enum class DuplicateLevel { L1, L2, L3, L4, L5, Manual }

data class DedupCopy(
    val id: CopyId,
    val remoteUniqueId: String?,
    val sizeBytes: Long?,
    val fastHash: String?,
    val title: String,
    val artists: List<String>,
    val durationMs: Long,
    val lossless: Boolean,
    val bitrateBps: Int?,
    val downloadedOrLocal: Boolean,
    val tagScore: Int,
    val priorityRank: Int,
    val timeEpochMs: Long,
    val fileName: String?,
)

data class DedupEdge(val a: CopyId, val b: CopyId, val level: DuplicateLevel)

data class PreferenceRules(
    val order: List<PreferenceRule>,
    val durationToleranceMs: Long,
    val preferNewestOnTie: Boolean,
)

enum class PreferenceRule {
    LocalOrDownloadedFirst,
    LosslessFirst,
    HigherBitrate,
    RicherTags,
    HigherSourcePriority,
    OlderFirst,
}

data class DedupCluster(
    val id: ClusterId,
    val level: DuplicateLevel,
    val memberIds: List<CopyId>,
    val preferredId: CopyId,
    val manualPreferred: Boolean,
)

data class DedupInput(
    val copies: List<DedupCopy>,
    val previousClusterByCopy: Map<CopyId, ClusterId>,
    val manualPreferred: Map<ClusterId, CopyId>,
    val forbiddenPairs: Set<Pair<CopyId, CopyId>>,
    val rules: PreferenceRules,
)

data class DedupResult(
    val clusters: List<DedupCluster>,
    val edges: List<DedupEdge>,
)

enum class HideMode { ShowAll, Hide }

interface DuplicateEngine {
    fun rebuild(input: DedupInput): DedupResult
    fun preferred(members: List<DedupCopy>, rules: PreferenceRules, pinned: CopyId?): CopyId
    fun applyHide(
        rows: List<LibraryRow>,
        mode: HideMode,
        preferredByCluster: Map<ClusterId, CopyId>,
    ): List<LibraryRow>
}
```

`DuplicateEngine` is a stateless class, not a service that scans the disk. `LibraryRepository` loads rows, calls `rebuild`, and writes the result. The functions are specified in [`../algorithms/duplicate-detection.md`](../algorithms/duplicate-detection.md). `tagScore` is computed by the repository: +4 artwork, +2 album, +2 non-empty artist, +1 embedded lyrics.

`Fingerprinter` is declared in this module and is not called in MVP:

```kotlin
data class AudioFingerprint(val version: Int, val bytes: ByteArray)

interface Fingerprinter {
    suspend fun fingerprint(copyId: CopyId): AudioFingerprint?
}
```

The Phase 0/1 binding returns `null`.

## :shared:metadata — lyrics and artwork resolvers

```kotlin
enum class LyricsSource { Embedded, Sidecar, LrcLib }

data class LyricLine(val timeMs: Long?, val text: String, val words: List<LyricWord> = emptyList())
data class LyricWord(val timeMs: Long, val text: String)

data class Lyrics(val lines: List<LyricLine>, val source: LyricsSource) {
    val isSynced: Boolean get() = lines.any { it.timeMs != null }
}

data class LyricsQuery(
    val copyId: CopyId,
    val title: String,
    val artist: String,
    val album: String?,
    val durationMs: Long,
)

sealed interface LyricsResult {
    data class Found(val lyrics: Lyrics) : LyricsResult
    data object NotFound : LyricsResult
    data class Unavailable(val error: NavaError) : LyricsResult
}

interface LyricsProvider {
    val id: LyricsSource
    suspend fun find(query: LyricsQuery): LyricsResult
}

interface LyricsRepository {
    suspend fun lyricsFor(copyId: CopyId): Lyrics?
    suspend fun setOffset(copyId: CopyId, offsetMs: Int)
    fun observe(copyId: CopyId): Flow<Lyrics?>
}
```

Phase 1 does not bind a network provider and does not show lyrics. The parser `LyricsText.parse` still lands in Phase 1 as a tested `commonMain` function because sidecar files are discovered then and stored raw. The repository and the screen are Phase 3. See [`../algorithms/lyrics.md`](../algorithms/lyrics.md).

`Resolver` (memory, disk, single-flight, miss tracking) is ported in Phase 3 for artwork and lyrics. Behavior matches the GramMusic resolver described in the algorithm doc: LRU memory, disk promotion, coalesce in-flight keys, throw means retry, null means miss.

## :shared:download — scheduler and cache

```kotlin
enum class DownloadPriority { Current, Next, Upcoming, Explicit }

data class PendingDownload(
    val key: String,
    val copyId: CopyId,
    val priority: DownloadPriority,
    val sequence: Int,
    val attempts: Int,
    val readyAtEpochMs: Long,
    val explicit: Boolean,
)

sealed interface DownloadFailureOutcome {
    data class RetryScheduled(val atEpochMs: Long) : DownloadFailureOutcome
    data object GivenUp : DownloadFailureOutcome
}

interface DownloadScheduler {
    val playbackProtectedKeys: Set<String>
    fun submit(copyId: CopyId, key: String, priority: DownloadPriority, nowEpochMs: Long)
    fun submitAll(items: List<Pair<CopyId, String>>, priority: DownloadPriority, nowEpochMs: Long)
    fun setPlaybackPlan(orderedKeys: List<Pair<CopyId, String>>, nowEpochMs: Long): List<String>
    fun nextAdmissible(nowEpochMs: Long): PendingDownload?
    fun start(key: String): PendingDownload?
    fun didFinish(key: String)
    fun didFail(key: String, retryable: Boolean, nowEpochMs: Long): DownloadFailureOutcome
    fun cancel(key: String)
    fun revive(nowEpochMs: Long)
    fun removeAll()
}

interface CacheLedger {
    fun evict(
        entries: List<CacheEntry>,
        budgetBytes: Long,
        protectedKeys: Set<String>,
    ): List<CacheEntry>
}

data class CacheEntry(
    val key: String,
    val bytes: Long,
    val lastAccessEpochMs: Long,
    val explicit: Boolean,
    val complete: Boolean,
)
```

Pure functions. The Android driver (WorkManager for bulk, the player for the current item) calls them. Spec: [`../algorithms/download-scheduler.md`](../algorithms/download-scheduler.md). Defaults: `maxConcurrent = 3`, `maxPlaybackLane = 2`, stream budget `2 GiB`.

## :shared:player:api — queue and PlayerController

```kotlin
enum class RepeatMode { Off, All, One }
enum class QueueOrigin { Context, UserQueue }

data class QueueEntry(
    val entryId: String,
    val copyId: CopyId,
    val origin: QueueOrigin,
)

data class PlayRequest(
    val copyIds: List<CopyId>,
    val startIndex: Int,
    val contextLabel: String?,
    val shuffle: Boolean,
)

data class PlayerState(
    val queue: List<QueueEntry>,
    val currentIndex: Int,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val shuffle: Boolean,
    val repeat: RepeatMode,
    val speed: Float,
    val error: NavaError?,
)

interface QueueManager {
    val snapshot: StateFlow<QueueSnapshot>
    fun play(request: PlayRequest)
    fun playNext(copyId: CopyId)
    fun addToQueue(copyId: CopyId)
    fun move(from: Int, to: Int)
    fun removeAt(index: Int)
    fun jump(index: Int)
    fun setShuffle(enabled: Boolean)
    fun cycleRepeat()
    fun onTrackEnded()
    fun skipNext(): Int?
    fun skipPrevious(positionMs: Long): Int?
}

data class QueueSnapshot(
    val entries: List<QueueEntry>,
    val unshuffled: List<QueueEntry>,
    val currentIndex: Int,
    val shuffle: Boolean,
    val repeat: RepeatMode,
    val contextLabel: String?,
)

interface PlayerController {
    val state: StateFlow<PlayerState>
    fun play(request: PlayRequest)
    fun toggle()
    fun pause()
    fun seekTo(positionMs: Long)
    fun next()
    fun previous()
    fun jumpTo(index: Int)
    fun playNext(copyId: CopyId)
    fun addToQueue(copyId: CopyId)
    fun move(from: Int, to: Int)
    fun removeAt(index: Int)
    fun setShuffle(enabled: Boolean)
    fun cycleRepeat()
    fun stop()
}
```

`QueueManager` is pure and is the source of truth for order (P1). `PlayerController` is implemented in `:android:player` (P1). Speed, pitch, and sleep timer are **not** on this interface until their tickets. Phase 2 adds:

```kotlin
fun setSpeed(speed: Float)
fun setPitchSemitones(semitones: Int)
fun setSleepTimer(request: SleepTimerRequest?)
```

`SleepTimerRequest` and the state machine are specified in [`../algorithms/sleep-timer.md`](../algorithms/sleep-timer.md) and implemented in P2, not stubbed in P1.

Queue behavior: [`../algorithms/playback-queue.md`](../algorithms/playback-queue.md).

## :shared:playlists

```kotlin
enum class PlaylistKind { Favorites, User, Smart }

data class Playlist(
    val id: PlaylistId,
    val kind: PlaylistKind,
    val title: String,
    val pinned: Boolean,
    val rules: SmartRules?,
)

data class PlaylistItemRef(
    val clusterId: ClusterId?,
    val pinnedCopyId: CopyId?,
    val position: Int,
)

interface PlaylistRepository {
    fun observeAll(): Flow<List<Playlist>>
    fun observeItems(id: PlaylistId): Flow<List<LibraryRow>>
    suspend fun favorite(copy: TrackCopy, clusterId: ClusterId?)
    suspend fun unfavorite(clusterId: ClusterId?, copyId: CopyId)
    fun observeFavoriteIds(): Flow<Set<ClusterId>>
    suspend fun create(title: String): PlaylistId
    suspend fun add(id: PlaylistId, copy: TrackCopy, clusterId: ClusterId?)
    suspend fun removeItem(id: PlaylistId, position: Int)
    suspend fun moveItem(id: PlaylistId, from: Int, to: Int)
}
```

Phase 1 implements `favorite`, `unfavorite`, and `observeFavoriteIds` only. `create` returns `NavaError.NotAvailable("playlists")` if called early; the Phase 1 UI does not call it. Smart rules: [`../algorithms/smart-playlists.md`](../algorithms/smart-playlists.md), Phase 3.

Favorites are one device-global playlist row created at first launch (`PlaylistKind.Favorites`, title from strings). Hearting writes `pinnedCopyId` and `clusterId`. Unhearting removes every item in that playlist with the same `clusterId`, or the same `pinnedCopyId` when the copy has no cluster.

## :shared:settings — SettingsStore

```kotlin
interface SettingsStore {
    val settings: Flow<AppSettings>
    suspend fun update(transform: (AppSettings) -> AppSettings)
}

data class AppSettings(
    val theme: ThemeSettings = ThemeSettings(),
    val library: LibrarySettings = LibrarySettings(),
    val playback: PlaybackSettings = PlaybackSettings(),
    val downloads: DownloadSettings = DownloadSettings(),
    val onboarding: OnboardingSettings = OnboardingSettings(),
)

enum class ThemeMode { System, Light, Dark, Amoled }
enum class ThemePreset { Ink, Ocean, Firuze, Dawn, Sunset, Forest, Mono, Rose }

data class ThemeSettings(
    val mode: ThemeMode = ThemeMode.System,
    val dynamicColor: Boolean = true,
    val preset: ThemePreset = ThemePreset.Ink,
    val useArtworkColor: Boolean = false,
)

data class LibrarySettings(
    val hideDuplicates: Boolean = false,
    val hideHintDismissed: Boolean = false,
    val minDurationMs: Long = 30_000,
    val preferenceRuleOrder: List<PreferenceRule> = PreferenceRule.entries,
    val preferNewestOnTie: Boolean = false,
    val durationToleranceMs: Long = 2_000,
    val sourceFilter: SourceFilter = SourceFilter.All,
)

data class PlaybackSettings(
    val resumeOnLaunch: Boolean = true,
    val gapless: Boolean = true,
)

data class DownloadSettings(
    val streamCacheLimitBytes: Long = 2L * 1024 * 1024 * 1024,
    val wifiOnlyExplicit: Boolean = true,
    val maxConcurrent: Int = 3,
    val playbackLane: Int = 2,
)

data class OnboardingSettings(
    val completed: Boolean = false,
    val audioPermissionHandled: Boolean = false,
    val notificationPermissionHandled: Boolean = false,
)
```

No secrets in `AppSettings`. Credentials use `SecureStore` ([`security.md`](security.md)).

Phase 1 theme UI writes `mode`, `dynamicColor`, and the three MVP presets. The other presets exist in the enum so the serializer does not grow later. The picker does not show them until Phase 4.

## :shared:ui:designsystem and feature modules

Design tokens and components: [`../ui/design-system.md`](../ui/design-system.md) and [`../ui/components.md`](../ui/components.md). Feature modules:

| Module | Phase | Screens |
|---|---|---|
| `:shared:ui:navigation` | P1 | Route types only |
| `:shared:ui:feature-auth` | P1 | Welcome through import |
| `:shared:ui:feature-library` | P1 | Library, album, artist, chat, search, favorites |
| `:shared:ui:feature-player` | P1 | Mini player, Now Playing, queue sheet |
| `:shared:ui:feature-settings` | P1 | Settings, theme, downloads placeholder, about |

Compose is shared. The Android activity only applies dynamic color (API 31+) by passing a `ColorScheme` into `NavaTheme`.

## :android:player

Implements `PlayerController`, hosts `NavaPlaybackService`, `TdlibDataSource`, and the media notification. ADR-0005. Package `io.github.sirtypeofficial.nava.player`.

## :android:local

Implements local `MusicSource`, SAF persistence, `ContentObserver`, and `TagReader`. Package `io.github.sirtypeofficial.nava.local`.

## :android:native

Checked-in or CI-downloaded `libtdjson.so` for `arm64-v8a` and `x86_64`, plus `NOTICE` for TDLib and OpenSSL. No source build on the developer PC.

## :android:app

`MainActivity`, Koin start, flavor manifests, `BuildConfig` credential prefill, backup rules. Depends on features and platform modules. Contains almost no UI of its own.

## What commonMain owns

| Logic | Module | Spec |
|---|---|---|
| Models and ids | model | this file |
| Duplicate rebuild, prefer, hide | dedup | algorithms/duplicate-detection.md |
| Telegram title parse | metadata or library | algorithms/telegram-metadata.md |
| Artist and album merge | library | algorithms/library-merge.md |
| Search fold and rank | library | algorithms/search-ranking.md |
| Download scheduler, cache eviction | download | algorithms/download-scheduler.md |
| Queue, shuffle, repeat, resume snapshot | player:api | algorithms/playback-queue.md |
| Sleep timer state machine | player:api in Phase 2 | algorithms/sleep-timer.md |
| LRC parse and line sync | metadata | algorithms/lyrics.md |
| Smart playlist evaluation | playlists in Phase 3 | algorithms/smart-playlists.md |
| Auth state mapping | telegram:api | this file and user-flows/telegram-setup.md |
| Theme token resolution from `ThemeSettings` | designsystem | ui/design-system.md |

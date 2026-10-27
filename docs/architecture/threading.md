# Threading and coroutines

Kotlin coroutines are the only concurrency tool. No raw `Thread`, no `ExecutorService` in shared code, no `GlobalScope`, no `runBlocking` on the main thread.

## Dispatchers

| Name | Use |
|---|---|
| `Dispatchers.Main` | Compose, ViewModel state writes that are already cheap, Media3 listener hops |
| `Dispatchers.Default` | Duplicate rebuild, search ranking, JSON, LRC parse of large files |
| `Dispatchers.IO` | Room is already suspending; use IO for file hash, tag read, SAF walk |
| `tdlib` | A single-thread dispatcher created with `newSingleThreadContext("nava-tdlib")` or a successor API. All `td_json_client` send and receive hops go through it |

Inject dispatchers with a small interface so tests use `StandardTestDispatcher`:

```kotlin
interface NavaDispatchers {
    val main: CoroutineDispatcher
    val default: CoroutineDispatcher
    val io: CoroutineDispatcher
    val tdlib: CoroutineDispatcher
}
```

Bind it in Koin. Tests pass `UnconfinedTestDispatcher` or a scheduler they control.

## Scopes

| Scope | Lifetime | What runs there |
|---|---|---|
| `Application` scope | process | TDLib update collector, library observer, player event collector |
| ViewModel `viewModelScope` | screen | one-shot loads, search debounce |
| Service scope | `NavaPlaybackService` | ExoPlayer callbacks turned into `PlayerState` |
| `coroutineScope` / `supervisorScope` inside a suspend function | the call | fan-out that must finish before the function returns |

`supervisorScope` is required for "sync all chats": one chat's TDLib error must not cancel the others. Collect failures into `SyncReport.failed`.

Do not launch from a composable except `LaunchedEffect` / `collectAsStateWithLifecycle`. Business work belongs in the ViewModel.

## TDLib

```mermaid
sequenceDiagram
  participant Caller
  participant Client as TelegramClient
  participant Loop as tdlib dispatcher
  participant Native as td_json_client
  Caller->>Client: suspend submitCode
  Client->>Loop: send JSON
  Loop->>Native: td_json_client_send
  Native-->>Loop: updateAuthorizationState
  Loop-->>Client: parse and complete the waiting call
  Client-->>Caller: AuthState
```

- `receive` runs in a loop on the `tdlib` dispatcher until `close`.
- Requests are matched by `@extra` integers.
- The loop never calls UI code. It updates `MutableStateFlow`s.
- A second `start` while the client is running is a no-op that returns the current state.

## Library rebuild

Scanning and dedup can take seconds. Rules:

- `sync` writes copies in batches of 200 inside a Room transaction per batch, not one transaction for the whole library.
- After a batch, call `DuplicateEngine.rebuild` on `Default`. For MVP sizes (tens of thousands) a full rebuild is acceptable if it stays off the main thread. Publish clusters at the end of the sync, not per row.
- Emit `LibrarySummary` from Room's `Flow` so the UI updates without polling.
- Hashing a local file reads at most 64 KiB from each end (`algorithms/duplicate-detection.md`) on `IO`.

## Player

- ExoPlayer is created and touched on the main thread, which is what Media3 expects.
- `TdlibDataSource.read` may block ExoPlayer's loader thread. It must not block main. Waiting for a TDLib prefix uses a timeout (ADR-0005), not a busy spin.
- `QueueManager` updates are synchronous and lock-free (single thread: main). The service calls `QueueManager` on main. Persistence of the snapshot is debounced 500 ms and written on `IO`.

## Cancellation

- Closing the screen cancels the ViewModel scope. In-flight search is cancelled. In-flight playback is not.
- Logout cancels the TDLib loop after `logOut` returns, then deletes files. Order is in [`security.md`](security.md).
- `JobCancellationException` is not logged as an error.

## Main-thread budget

A function on `Main` does not parse a library, hash a file, or query the network. ViewModels `collect` repository flows with `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)`.

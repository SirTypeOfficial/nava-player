# Error handling

Errors that cross a module boundary are `NavaError`. Throw it from suspend functions. Do not throw generic `IllegalStateException` for a condition the user can hit. Do not catch `Throwable` except at a process boundary (the TDLib loop and the player listener), where the catch publishes `NavaError.Unknown` and keeps the loop alive.

## Type

```kotlin
sealed interface NavaError {
    val code: String

    sealed interface Auth : NavaError {
        data object InvalidCredentials : Auth { override val code = "auth.credentials" }
        data object InvalidPhone : Auth { override val code = "auth.phone" }
        data object InvalidCode : Auth { override val code = "auth.code" }
        data object CodeExpired : Auth { override val code = "auth.code.expired" }
        data object InvalidPassword : Auth { override val code = "auth.password" }
        data class FloodWait(val retryAfterSeconds: Int) : Auth {
            override val code = "auth.flood"
        }
        data object RegistrationNotSupported : Auth { override val code = "auth.registration" }
        data object QrExpired : Auth { override val code = "auth.qr" }
    }

    sealed interface Telegram : NavaError {
        data object Offline : Telegram { override val code = "tg.offline" }
        data object Deleted : Telegram { override val code = "tg.deleted" }
        data object UnsupportedFormat : Telegram { override val code = "tg.format" }
        data class Backend(val tdlibCode: Int) : Telegram { override val code = "tg.backend" }
    }

    sealed interface Storage : NavaError {
        data object PermissionMissing : Storage { override val code = "storage.permission" }
        data object Io : Storage { override val code = "storage.io" }
        data object NoSpace : Storage { override val code = "storage.space" }
    }

    sealed interface Playback : NavaError {
        data object NotPlayable : Playback { override val code = "play.not" }
        data object SourceTimeout : Playback { override val code = "play.timeout" }
        data object Decoder : Playback { override val code = "play.decoder" }
    }

    data class NotAvailable(val feature: String) : NavaError {
        override val code = "na.$feature"
    }

    data class NotFound(val subject: String) : NavaError {
        override val code = "missing.$subject"
    }

    data class Unknown(val debugId: String) : NavaError {
        override val code = "unknown"
    }
}
```

`debugId` is a short random id written to logcat next to the stack trace. The UI shows "Something went wrong" plus that id, never the exception message. Exception messages from TDLib sometimes echo the request.

## User-facing text

`NavaError.userMessageKey(): String` returns a string resource name from [`../ui/localization-rtl.md`](../ui/localization-rtl.md). Composables resolve the key. They do not `when` on errors ad hoc with hard-coded English, except in previews.

| Error | What the user can do |
|---|---|
| `InvalidCredentials` | Edit api id and hash |
| `InvalidPhone` | Edit the number |
| `InvalidCode` | Re-enter the code |
| `CodeExpired` | Request a new code |
| `InvalidPassword` | Re-enter the 2FA password |
| `FloodWait` | The screen shows the seconds and disables the button until then |
| `RegistrationNotSupported` | Explains the number is not registered. No sign-up form |
| `Telegram.Offline` | Retry. Playback of local and fully downloaded files still works |
| `Telegram.Deleted` | The row is marked unavailable. Auto-skip will pass it |
| `PermissionMissing` | Open the permission screen or system settings |
| `Playback.SourceTimeout` | Retry once, then auto-skip |
| `Storage.NoSpace` | Settings shows cache clearing |

## Retry

| Situation | Policy |
|---|---|
| TDLib `FLOOD_WAIT_N` | Wait N seconds. Do not tight-loop |
| Playback of the current item, network blip | Up to 4 retries, delays 0.5s, 1s, 2s, 4s, then `SourceTimeout` |
| Bulk download | The scheduler's backoff, max 8 attempts (`algorithms/download-scheduler.md`) |
| Permanent: deleted message, bad credentials, unsupported container we already sniffed | No retry |
| Cancellation | No retry, no error banner |

`DownloadScheduler.isWorthRetrying` is the download policy. The player retry is separate and only for the item that is supposed to be audible now.

Auto-skip: after `Playback.NotPlayable` or a exhausted retry, `QueueManager` advances. It will not skip more than `queue.size - 1` times in a row. Then it pauses and sets `PlayerState.error`.

## Logging

- Log `code` and `debugId`.
- Never log phone, code, password, `api_hash`, `databaseEncryptionKey`, caption, or file path that contains a username.
- Release builds use `Log.WARN` and above for our tag `Nava`. TDLib verbosity 1.

## Boundaries

```mermaid
flowchart LR
  Ui[Composable]
  Vm[ViewModel]
  Repo[Repository]
  Ext[TDLib or disk]
  Ext -->|throw NavaError| Repo
  Repo -->|Result or throw| Vm
  Vm -->|UiState.Error| Ui
```

ViewModels expose:

```kotlin
sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Ready<T>(val value: T) : LoadState<T>
    data class Failed(val error: NavaError) : LoadState<Nothing>
}
```

Empty is not `Failed`. An empty library is `Ready` with an empty list, and the screen shows the empty state from the screen spec.

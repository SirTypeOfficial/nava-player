# Dependency injection

Koin is the container (ADR-0004). Constructors are the API. Koin is how the Android process connects them. A class that pulls `GlobalContext.get()` from inside a function is a bug.

## Modules

Each Gradle module exposes one function:

```kotlin
fun libraryModule(): Module = module {
    single<DuplicateEngine> { DuplicateEngineImpl() }
    single<LibraryRepository> { LibraryRepositoryImpl(get(), get(), get(), get(), get()) }
}
```

`:android:app` loads them:

```kotlin
startKoin {
    androidContext(this@NavaApplication)
    modules(
        dispatchersModule(),
        databaseModule(),
        settingsModule(),
        secureModule(),
        telegramModule(),
        localModule(),
        libraryModule(),
        playlistModule(),
        downloadModule(),
        playerModule(),
        viewModelModule(),
    )
}
```

| Koin module | Binds | Scope |
|---|---|---|
| `dispatchersModule` | `NavaDispatchers` | single |
| `databaseModule` | Room database, DAOs | single |
| `settingsModule` | `SettingsStore` | single |
| `secureModule` | `SecureStore` | single, Android |
| `telegramModule` | `TelegramClient` | single. Demo flag selects mock vs JSON client |
| `localModule` | local `MusicSource`, `TagReader` | single, Android |
| `libraryModule` | `LibraryRepository`, `DuplicateEngine` | single |
| `playlistModule` | `PlaylistRepository` | single |
| `downloadModule` | `DownloadScheduler`, `CacheLedger` | single |
| `playerModule` | `QueueManager`, `PlayerController` | single, Android |
| `viewModelModule` | `viewModel { LibraryViewModel(get(), get()) }` and the other ViewModels | factory via `viewModel` |

`QueueManager` is a `single` so the service and the UI share it. `PlayerController`'s Android implementation is also a `single` that talks to the service. It is not created per screen.

## ViewModels

```kotlin
class LibraryViewModel(
    private val library: LibraryRepository,
    private val settings: SettingsStore,
    private val playlists: PlaylistRepository,
) : ViewModel()
```

The Android target uses `androidx.lifecycle.ViewModel`. The same class sits in `commonMain`. The Koin `viewModel { }` DSL is called from `androidMain`. Compose gets it with `koinViewModel()`.

ViewModels do not take `Context`. If a screen must open a system setting, the composable does, in the Android app or via a small `SystemNavigator` interface implemented in `androidMain`.

## Demo switch

```kotlin
single<TelegramClient> {
    if (get<DemoGate>().isDemo()) MockTelegramClient()
    else TdJsonTelegramClient(get(), get(), get())
}
```

`DemoGate` reads `SettingsStore` and the onboarding choice. Changing demo mode restarts the process (`ProcessPhoenix` is not required: finish affinity and start the activity). Document the restart in the telegram flow. Do not try to hot-swap a live TDLib client and the mock in one process without `close()`.

## Tests

- Unit tests construct the class with fakes. No Koin.
- One test, `KoinGraphTest`, starts the production modules with a fake `Context` and `checkModules()` so a missing `get()` fails CI.
- Robolectric UI tests load a test module that replaces `PlayerController` and `TelegramClient`.

## What not to inject

- Design tokens (read them from `NavaTheme` composition locals).
- String resources (composables call `stringResource`).
- The current `NavController` (pass lambdas into the screen: `onAlbumClick: (AlbumId) -> Unit`).

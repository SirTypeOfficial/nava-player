---
name: kotlin-multiplatform-architecture
description: Module layout, layer boundaries, expect/actual, Koin DI and state-holder rules for Nava's Kotlin Multiplatform shared core (Android now, iOS later). Use when creating a module or feature, deciding where code lives (commonMain vs androidMain), wiring DI, or reviewing architecture.
metadata:
  author: Nava contributors
  license: GPL-3.0-or-later
  inspired-by: mmiani/kotlin-kmp-claude-agent-skills (Apache-2.0), Kotlin/kotlin-agent-skills (Apache-2.0), maxrave-dev/kotlin-footguns kmp-architecture-footguns (GPL-3.0)
---

# KMP architecture for Nava

Goal: keep logic in `commonMain` so a later iOS app adds UI and platform implementations only. Standing rule (`AGENTS.md` section 10): platform code stays behind interfaces, and shared APIs take no Android types. Names in the diagram (`app-android`, `shared/domain`, …) are aliases. `docs/architecture/overview.md` and `docs/SKILLS.md` win.

## Module map (keep dependency arrows pointing down)

```
app-android            (application: Activity, MediaLibraryService, Manifest, DI start)
  └─ shared/ui          (Compose Multiplatform screens, theme, navigation)   [optional for iOS]
       └─ shared/feature-*   (presenters/ViewModels + UiState per feature)
            └─ shared/domain   (pure Kotlin: models, use cases, repository interfaces, dedup algorithm)
            └─ shared/data     (Room KMP, DataStore, repository impls, source adapters)
                 └─ shared/source-telegram (TDLib adapter, androidMain/iosMain actuals)
                 └─ shared/source-local    (MediaStore actual on Android, MPMediaLibrary/Files on iOS)
            └─ shared/core     (dispatchers, Result/Error types, logging, time, ids)
build-logic/            (convention plugins: nava.kmp.library, nava.android.app, nava.compose)
```

Rules:
- Domain modules have zero Android, iOS, or TDLib imports. They define `TrackSource` (Telegram, Local), `Track`, `Album`, `Artist`, `Playlist`, `DuplicateGroup`, and repository interfaces. No `android.*` types in shared APIs.
- Platform APIs enter only through interfaces in `domain`/`core` implemented in `androidMain`/`iosMain`, or via `expect`/`actual` for tiny primitives (file paths, clock, hashing). Prefer interface + DI over `expect class`.
- Playback engine (Media3) is Android-only: expose a `PlayerController` interface in `shared/domain`; implement in `app-android`. iOS will implement with AVPlayer.
- Never let TDLib `TdApi.*` types leak above `source-telegram`. Map to domain models at the boundary.
- One feature = one package with `XxxUiState` (immutable data class), `XxxEvent` (sealed), `XxxViewModel`/presenter exposing `StateFlow<XxxUiState>`.

## State and concurrency
- Use `androidx.lifecycle:lifecycle-viewmodel` (KMP) for state holders; expose `StateFlow` via `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)`.
- One-off effects: `Channel<Effect>(Channel.BUFFERED).receiveAsFlow()`; never `SharedFlow(replay=1)` for navigation.
- Inject `CoroutineDispatcher`s (`DispatcherProvider`), never hardcode `Dispatchers.IO` in shared code (tests need `StandardTestDispatcher`).
- Collections in UiState: `kotlinx.collections.immutable` `ImmutableList` for Compose stability.

## DI (Koin 4.x)
- One Koin `module` per Gradle module; `startKoin` only in `app-android` (and later the iOS entry point).
- Use constructor DSL (`singleOf(::Repo) bind RepoApi::class`, `viewModelOf(::LibraryViewModel)`).
- Run `verify()`/`checkModules` in a JVM unit test so missing bindings fail CI, not runtime.

## Gradle
- Versions only in `gradle/libs.versions.toml`; shared config only in `build-logic` convention plugins.
- AGP 9+: KMP library modules use `com.android.kotlin.multiplatform.library`; the app module stays a plain Android application (do not make the app module itself multiplatform). See vendor skill `kmp-architecture-footguns` → `kmp-module-split-for-packaging`.

## Checklist before adding code
1. Which layer owns this invariant? Put it there, nowhere else.
2. Can it be `commonMain`? If it touches Android APIs, hide behind an interface.
3. Is there a test in `commonTest` for the domain logic (dedup, queue, sorting)?
4. Did a new module get a convention plugin instead of copy-pasted Gradle?

Deep traps: open `../vendor/kotlin-footguns/kmp-architecture-footguns/SKILL.md` only when shaping modules/DI or a platform-specific bug appears.

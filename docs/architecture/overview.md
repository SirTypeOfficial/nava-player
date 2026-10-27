# Architecture overview

Nava is a Kotlin Multiplatform project. Android is the only shipping application in Phases 0–5. Shared modules still compile an iOS target so Android APIs cannot leak into the core. The product rules are in [`../HANDBOOK.md`](../HANDBOOK.md). Decisions are in [`../adr/`](../adr/).

## Layers

```mermaid
flowchart TB
  subgraph presentation [Presentation]
    App[":android:app"]
    Features[":shared:ui:feature-*"]
    Design[":shared:ui:designsystem"]
  end
  subgraph domain [Domain]
    Library[":shared:library"]
    Dedup[":shared:dedup"]
    Playlists[":shared:playlists"]
    PlayerApi[":shared:player:api"]
    Meta[":shared:metadata"]
    Download[":shared:download"]
  end
  subgraph data [Data]
    Db[":shared:database"]
    Settings[":shared:settings"]
    TgApi[":shared:telegram:api"]
    LocalApi[":shared:local"]
    Model[":shared:model"]
  end
  subgraph platform [Platform]
    Player[":android:player"]
    LocalAnd[":android:local"]
    TdJson[":shared:telegram:tdjson"]
    Native[":android:native"]
  end
  App --> Features
  App --> Player
  App --> LocalAnd
  Features --> Design
  Features --> Library
  Features --> Playlists
  Features --> PlayerApi
  Features --> Settings
  Library --> Dedup
  Library --> Db
  Library --> Meta
  Library --> TgApi
  Library --> LocalApi
  Playlists --> Db
  Playlists --> Model
  Download --> Model
  Player --> PlayerApi
  Player --> Download
  Player --> TgApi
  LocalAnd --> LocalApi
  TdJson --> TgApi
  Native --> TdJson
  Db --> Model
  Settings --> Model
  TgApi --> Model
  LocalApi --> Model
  Meta --> Model
  Dedup --> Model
```

Rules:

- **Presentation** draws state and sends intents. It does not read DAOs, start TDLib, or touch ExoPlayer.
- **Domain** decides what a song, a cluster, a queue, and a playlist are. It is pure Kotlin plus repositories that hide I/O.
- **Data** is Room, DataStore, TDLib, MediaStore, and the network clients used for lyrics and artwork later.
- **Platform** implements the interfaces the domain declared.

A feature ViewModel calls a repository or `PlayerController`. It does not construct a `TrackCopy` by scraping a UI row.

## Module graph

Gradle paths match PLAN section 2.3, with two additions that the plan's text already implies: `:shared:ui:navigation` for the route types (ADR-0008) and `:shared:telegram:mock` for the demo client.

```mermaid
flowchart LR
  model[":shared:model"]
  db[":shared:database"]
  settings[":shared:settings"]
  tgApi[":shared:telegram:api"]
  tgJson[":shared:telegram:tdjson"]
  tgMock[":shared:telegram:mock"]
  local[":shared:local"]
  library[":shared:library"]
  dedup[":shared:dedup"]
  playlists[":shared:playlists"]
  meta[":shared:metadata"]
  download[":shared:download"]
  playerApi[":shared:player:api"]
  design[":shared:ui:designsystem"]
  nav[":shared:ui:navigation"]
  uiLib[":shared:ui:feature-library"]
  uiPlayer[":shared:ui:feature-player"]
  uiAuth[":shared:ui:feature-auth"]
  uiSettings[":shared:ui:feature-settings"]
  andPlayer[":android:player"]
  andLocal[":android:local"]
  andNative[":android:native"]
  andApp[":android:app"]
  db --> model
  settings --> model
  tgApi --> model
  tgJson --> tgApi
  tgMock --> tgApi
  local --> model
  dedup --> model
  meta --> model
  download --> model
  playerApi --> model
  library --> model
  library --> dedup
  library --> db
  library --> meta
  library --> tgApi
  library --> local
  playlists --> model
  playlists --> db
  uiLib --> design
  uiLib --> nav
  uiLib --> library
  uiLib --> playlists
  uiPlayer --> design
  uiPlayer --> playerApi
  uiAuth --> design
  uiAuth --> tgApi
  uiSettings --> design
  uiSettings --> settings
  andPlayer --> playerApi
  andPlayer --> download
  andPlayer --> tgApi
  andLocal --> local
  andApp --> uiLib
  andApp --> uiPlayer
  andApp --> uiAuth
  andApp --> uiSettings
  andApp --> andPlayer
  andApp --> andLocal
  andApp --> tgJson
  andApp --> tgMock
  tgJson --> andNative
```

Phase 2+ modules (`:shared:scrobble`, `:android:widget`, `:android:auto`, `:android:wear`, `:ios:app`) are not created in Phase 0. Add the Gradle project in the ticket that first needs it. Do not create empty shells for Wear and Auto.

`:shared:player:api` holds `PlayerController`, `QueueManager`, and the sleep-timer state machine. Phase 1 implements queue and transport. Sleep-timer methods exist on the state machine in Phase 2; do not add dead methods in the Phase 1 interface. See [`modules.md`](modules.md).

## Source sets

| Source set | May contain | Must not contain |
|---|---|---|
| `commonMain` | Models, pure engines, repositories' interfaces, Compose UI that only needs Compose Multiplatform, Ktor client API | `android.*`, `androidx.media3.*`, `java.awt.*`, Hilt, OkHttp types, JNI |
| `androidMain` | ExoPlayer, MediaStore, SAF, Keystore, WorkManager, Coil Android engine, Ktor OkHttp engine | iOS frameworks |
| `iosMain` | Actuals that compile: stubs that return "not linked" are allowed in Phase 0 if the test target is Android. Do not pretend playback works. | Android SDK |

`commonTest` holds the algorithm tests. `androidUnitTest` holds Room, Robolectric, and Compose tests.

## Threads, errors, DI

- Coroutines and `Flow` are the only concurrency tools. See [`threading.md`](threading.md).
- Failures become `NavaError`. See [`errors.md`](errors.md).
- Koin wires the graph. Constructors are the real injection. See [`di.md`](di.md).
- Who may depend on whom is [`dependencies.md`](dependencies.md).

## Process shape on Android

```mermaid
flowchart TB
  Activity["MainActivity one task"]
  Vm["ViewModels in the Activity scope or the navigation back stack"]
  Graph["Koin graph in NavaApplication"]
  Service["NavaPlaybackService"]
  Td["TDLib client thread"]
  Db["Room on the IO dispatcher"]
  Activity --> Vm
  Vm --> Graph
  Service --> Graph
  Graph --> Db
  Graph --> Td
  Service --> Td
```

There is one process in MVP. The playback service and the UI share the Koin graph and the same `QueueManager` instance (`single`). If the process dies, both die, and the next launch restores the queue from Room (see persistence).

## Build and flavors

- JDK 21, Gradle wrapper starting at 9.2.0, version catalog, convention plugins in `build-logic`. Exact AGP and Kotlin versions are chosen in ticket P0-01 from the compatibility matrix, then written into `gradle/libs.versions.toml`.
- Flavors: ADR-0006.
- `minSdk` 26, `compileSdk` 36, `targetSdk` 36.
- CI on Linux: lint, detekt, unit tests, `assembleFossDebug`. CI on macOS: compile iOS targets only.

## Related documents

| Topic | File |
|---|---|
| Public interfaces | [`modules.md`](modules.md) |
| Import rules | [`dependencies.md`](dependencies.md) |
| Coroutines | [`threading.md`](threading.md) |
| Errors | [`errors.md`](errors.md) |
| Koin | [`di.md`](di.md) |
| Schema | [`persistence.md`](persistence.md) |
| Files on disk | [`caching-and-storage.md`](caching-and-storage.md) |
| Credentials and session | [`security.md`](security.md) |

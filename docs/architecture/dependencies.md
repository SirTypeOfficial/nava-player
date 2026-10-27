# Dependency rules

The module graph in [`overview.md`](overview.md) is the allowed edge list. A new Gradle dependency that is not on that graph needs an ADR edit in the same PR.

## Direction

Dependencies point inward: app and Android modules depend on shared modules. Shared modules do not depend on `:android:*`. Feature UI depends on domain interfaces and the design system. Domain does not depend on Compose. `model` depends on no other module.

```mermaid
flowchart TB
  android[Android app and platform modules]
  ui[shared ui]
  domain[shared domain]
  data[shared data]
  model[shared model]
  android --> ui
  android --> domain
  android --> data
  ui --> domain
  ui --> data
  domain --> data
  data --> model
  domain --> model
```

`:shared:library` may depend on `:shared:database` because it is the repository implementation. Feature UI may not.

## Forbidden imports

| In | Forbidden |
|---|---|
| any `commonMain` | `android.*`, `androidx.media3.*`, `com.google.firebase.*`, `dagger.*`, `javax.inject.*`, `java.awt.*`, `okhttp3.*`, `org.drinkless.tdlib.*` |
| `:shared:model` | Room, Koin, Ktor, Compose |
| `:shared:ui:*` | Room DAO classes, `TelegramClient` implementation types, `ExoPlayer` |
| `:shared:dedup`, `:shared:download`, `:shared:player:api` | Room, Ktor, Android |
| `foss` source set | Firebase, Play Services, ML Kit, Cast |

`org.drinkless.tdlib` is allowed only in `androidMain` of `:shared:telegram:tdjson`, and only if ADR-0002's fallback is recorded as in use.

## Public API

- A module's public API is the types in its top-level package that are not marked `internal`.
- DAOs and entities are public inside `:shared:database` and `internal` to everyone else via the repository. Kotlin `internal` does not cross Gradle modules, so the database module must not be a dependency of feature modules. Only `:shared:library`, `:shared:playlists`, and the Android player (queue restore) depend on it.
- Features take interfaces from `modules.md` in their constructors.

## Version catalog

Every external coordinate lives in `gradle/libs.versions.toml`. Build files use aliases. No `1.2.3` literal in a `build.gradle.kts` except inside the catalog.

Convention plugins live in `build-logic`:

| Plugin id | Applies |
|---|---|
| `nava.kmp.library` | Kotlin multiplatform, android library target, explicit API, SPDX check later |
| `nava.android.app` | Application, flavors, Compose, BuildConfig |
| `nava.compose` | Compose compiler and Compose Multiplatform dependencies |

## Tests and fakes

- `commonTest` may depend on `kotlin.test` and Turbine.
- Fakes (`FakeLibraryRepository`, `InMemorySettingsStore`, `MockTelegramClient`) live in the module's `commonMain` only if the demo build needs them. Test-only fakes live in `commonTest` and are not shipped. `MockTelegramClient` is the exception: it ships, because demo mode uses it, in `:shared:telegram:mock`.
- The Android app selects `MockTelegramClient` when demo mode is on and `TdJsonTelegramClient` otherwise. That `if` is in the Koin module, not in a composable.

## Adding a module

1. Put it on the diagram in `overview.md` in the same PR.
2. Give it a package under `io.github.sirtypeofficial.nava`.
3. Add a Koin module function, even if it is empty, and register it from the app.
4. Do not add a module "for later". Phase 4 modules are created in Phase 4.

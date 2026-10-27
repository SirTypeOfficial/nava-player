# ADR-0001: Kotlin Multiplatform from day one

- Status: Proposed
- Date: 2026-10-27
- Deciders: default from `docs/PLAN.md` section 2.2, pending product-owner confirmation

## Context

Nava's Android app must ship first, and an iOS app is a stated later goal. The library, duplicate engine, playlists, lyrics parser, metadata merge, download scheduler, and settings are the parts that are expensive to write twice. PLAN section 13 asks whether to start with KMP or with a pure Android project.

The iOS app itself needs macOS and Xcode. The Windows development PC cannot run it. A compile-only iOS target in CI still stops Android-only APIs from leaking into shared code.

## Decision

Start with Kotlin Multiplatform.

- Shared modules use `androidTarget()` plus `iosArm64()` and `iosSimulatorArm64()`.
- Phase 0 CI on a macOS runner compiles the iOS targets. It does not build an Xcode app.
- UI that can be shared is Jetpack Compose with Compose Multiplatform libraries.
- Playback, the media service, MediaStore, SAF, notifications, widgets, Android Auto, and dynamic color stay in `androidMain` or `:android:*` modules behind common interfaces.
- Expect/actual is limited to the edges listed in `docs/architecture/modules.md`.

## Options considered

1. **KMP now (chosen).** Shared logic is tested once. Phase 0 costs an extra skeleton (build logic, iOS target, TL codegen). If iOS is never built, the extra cost is the module boundaries and CI, not a second app.
2. **Android only, extract later.** Faster first week. Every Android import becomes a migration. The duplicate engine and queue rules would be rewritten under pressure.
3. **Share nothing, rewrite the iOS app in Swift later.** Throws away the reason to study GramMusic's pure schedulers and parsers.

## Consequences

- Hilt, Retrofit, jaudiotagger, and ExoPlayer are not allowed in `commonMain`.
- Room, DataStore, Koin, Ktor, and Coil must be the multiplatform artifacts.
- A ticket that cannot be written in common code without an Android import moves the Android part behind an interface instead of "temporarily" importing Android.
- Reverse this decision before ticket P0-02. After the module graph exists, switching to Android-only means deleting the iOS targets, not a small edit.

## Confirmation

The product owner confirms or rejects this ADR. Silence means implement it.

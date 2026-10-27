# ADR-0004: Koin for dependency injection

- Status: Proposed
- Date: 2026-10-27
- Deciders: default from `docs/PLAN.md` section 2.1, pending product-owner confirmation

## Context

Shared ViewModels, repositories, and the Telegram client need a graph that works off the JVM. Hilt is the usual Android choice and does not run on iOS native. kotlin-inject is compile-time and multiplatform, with more boilerplate. Koin is runtime, multiplatform, and already named in the plan.

The graph is not huge. A runtime container is enough. Constructor injection stays mandatory either way so tests can build objects without Koin.

## Decision

Use **Koin**.

- One module per Gradle module, registered from `:android:app` (and later the iOS host).
- Bind interfaces to implementations. Feature code asks for `LibraryRepository`, `PlayerController`, `TelegramClient`, `SettingsStore`, never for a concrete class that touches Android.
- `androidContext` appears only in Android Koin modules.
- Tests use the constructor or a test module. They do not start the production graph unless the ticket is the wiring smoke test.
- No Hilt, no Dagger, no `javax.inject` in `commonMain`.

## Options considered

1. **Koin (chosen).** Works on both targets. Failure mode is a missing definition at startup, which the smoke test catches.
2. **Hilt on Android plus manual composition in common code.** Two styles, and the shared ViewModels still need a home.
3. **kotlin-inject.** Compile-time safety. More build setup before the first screen. Revisit only if Koin startup or verification becomes a real problem. Do not mix it with Koin.

## Consequences

- Adding a dependency is a Koin `single` or `factory` plus a constructor parameter. Service locators inside functions are a review reject.
- Reverse this decision before P0-11 (the wiring smoke test).

## Confirmation

The product owner confirms or rejects this ADR. Silence means implement it.

# ADR-0002: TDLib packaging and the Kotlin API

> **Superseded for Android by Java/JNI (2026-10-28).** Android milestone 0.4.0 uses the official Java interface (`org.drinkless.tdlib.Client`, `org.drinkless.tdlib.TdApi`) and `libtdjni.so` from TDLib 1.8.69. The `td_json` client and generated Kotlin in the decision below stay the recorded option for a later shared iOS client. This note does not replace that text.

- Status: Proposed
- Date: 2026-10-27
- Deciders: default from `docs/PLAN.md` sections 2.1 and 5, pending product-owner confirmation

## Context

The app talks to Telegram only through official TDLib. GramMusic iOS pins TDLib 1.8.64 at commit `e0943d06` via TDLibKit. Community Android AARs exist and are not produced by the TDLib maintainers. PLAN also requires OpenSSL 3.x so the native dependency stays compatible with GPL-3.0-or-later.

The Kotlin API can be the Java `org.drinkless.tdlib.TdApi` classes (JNI, Android-only) or JSON through `td_json_client` with types generated from `td_api.tl` (works on Android and iOS).

Users must supply their own `api_id` and `api_hash`. Developers may pre-fill a debug build from `local.properties`. Those are different paths and must not be collapsed into "the hash lives in BuildConfig".

## Decision

1. Build official TDLib from the commit in [`../TDLIB_VERSION.md`](../TDLIB_VERSION.md) with OpenSSL 3.x in GitHub Actions. Publish the `libtdjson.so` artifacts for `arm64-v8a` and `x86_64` only. Do not build TDLib on the Windows PC and do not install the NDK for it in Phase 0. The table currently names version **1.8.69** and a commit of `PLACEHOLDER`. Do not substitute GramMusic's `e0943d06` (1.8.64) unless this ADR is revised. Do not build while the commit is still `PLACEHOLDER`.
2. The shared client speaks JSON. `TelegramClient` and the generated TL models live in `commonMain`. `TdTransport` is expect/actual: JNI `td_json_client` on Android, cinterop on iOS later.
3. Generate Kotlin from `td_api.tl` at the commit in `docs/TDLIB_VERSION.md`. Check the generated sources in. The generator has no network at app runtime. Skip generation while the commit is `PLACEHOLDER`.
4. Do not depend on a community TDlib AAR.
5. If the generator cannot represent a type the MVP needs, the fallback is the official Java `TdApi` classes **inside `androidMain` only**, still behind `TelegramClient`. Record that fallback in this ADR before using it. Do not expose `TdApi` types above `:shared:telegram:tdjson`.
6. Credentials:
   - Product path: the user types `api_id` and `api_hash` in the app. They are stored in `SecureStore`, not in Room and not in DataStore.
   - Debug prefill: `local.properties` or `TELEGRAM_API_ID` / `TELEGRAM_API_HASH` may populate `BuildConfig` for local and CI debug builds. Placeholder `0` and `""` means "no prefill".
   - `SecureStore` wins when it is non-empty. BuildConfig is consulted only when SecureStore has no credentials.
   - A release APK with placeholder BuildConfig and an empty SecureStore can open Demo mode and the credential screen. It must not crash.

## Options considered

1. **Official JSON client + codegen (chosen).** One client for Android and iOS. JSON is slightly slower than the typed JNI classes; playback does not care.
2. **Java `TdApi` only.** Faster to call, and it blocks sharing the auth state machine's types with iOS.
3. **Community AAR.** Rejected. Supply chain is not the TDLib release process, and the version would drift from the iOS pin.

## Consequences

- Phase 0 includes a codegen ticket and a native-build workflow ticket. The app does not vendor TDLib source.
- `databaseEncryptionKey` is 32 random bytes created on device, wrapped by Android Keystore. It is not the empty key GramMusic used.
- TDLib verbosity is 1 in release and 2 in debug. The log sink redacts phone numbers, codes, passwords, and hashes.
- Reverse the packaging choice before P0-12 (codegen) or P0-16 (native workflow). The credential split is safe to keep even if packaging changes.

## Confirmation

The product owner confirms or rejects this ADR. Silence means implement it.

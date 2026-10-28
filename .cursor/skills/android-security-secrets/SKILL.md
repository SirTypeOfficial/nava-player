---
name: android-security-secrets
description: Security for Nava - secret handling (api_id/api_hash, upload keystore, telegram.properties), ~/.nava-keys outside the repo, TDLib DB encryption via Android Keystore, exported components, permissions, FileProvider, network security, logging hygiene, and license/branding compliance. Use when touching credentials, manifest, permissions, file sharing, logging, signing, or before any commit/PR.
metadata:
  author: Nava contributors
  license: GPL-3.0-or-later
  inspired-by: android/skills android-permissions-security & android-intent-security (Apache-2.0), OWASP MASVS
---

# Security and secrets

## Secrets (never print, never commit)
Standing rule: `AGENTS.md` section 2.

- All key files live only in `~/.nava-keys/` outside the repo: `nava-release.jks`, `keystore.properties`, `telegram.properties`, `google-services.json`. Never commit or print them. Also never commit `local.properties`, TDLib `.so` files, or generated `TdApi.java`.
- Signing: Gradle reads `keystore.properties` from `-Pnava.signingProperties`, else `NAVA_SIGNING_PROPERTIES`, else `~/.nava-keys/keystore.properties` (`docs/RELEASING.md`). Every update is signed with that same upload key. Losing the key blocks updates. Skill `release-build`.
- Telegram build keys: `TELEGRAM_API_ID` and `TELEGRAM_API_HASH` only from `~/.nava-keys/telegram.properties` into `BuildConfig` (debug and release). Path override: `-Pnava.telegramProperties` or `NAVA_TELEGRAM_PROPERTIES`. The runtime credential screen is an advanced override. Without the file the build still succeeds and asks at runtime. Release builds do not read `local.properties` or the process environment for these keys. Never hardcode them. Values the user saves on the credential screen win over BuildConfig (`docs/architecture/security.md`).
- `.gitignore` must contain: `local.properties`, `*.jks`, `*.keystore`, `keystore.properties`, `google-services.json`, `telegram.properties`, `/secrets/`.
- Agents: never `Get-Content`, `type`, or `cat` those files, and never echo env secrets. Check presence with `Test-Path` only. Never paste secrets into chat, PRs, issues, logs, or commit messages. If a secret leaks, stop and tell the owner.
- Pre-commit: run `gitleaks protect --staged` when it is installed. Otherwise scan the staged diff for `api_hash`, `BEGIN PRIVATE`, and keystore filenames without printing file contents.

## On-device data
- TDLib `databaseEncryptionKey`: 32 random bytes, encrypted with an AES-GCM key from Android Keystore (`KeyGenParameterSpec`, `PURPOSE_ENCRYPT|DECRYPT`), ciphertext stored in app-private file. Lost key = re-login (acceptable).
- `android:allowBackup="false"` or explicit `dataExtractionRules` excluding TDLib DB/session and DataStore tokens.
- No session data on external storage. Downloads exported to Music folder only on explicit user action via MediaStore.

## Manifest and IPC
- Every component `android:exported` explicit; only launcher activity and the MediaLibraryService are exported. Validate `MediaSession` controllers in `onConnect` (allow system UI, Android Auto, Bluetooth; restrict custom commands to own package).
- PendingIntents: `FLAG_IMMUTABLE` + explicit intents.
- Share/artwork URIs via `FileProvider` with narrow paths; grant `FLAG_GRANT_READ_URI_PERMISSION` per intent.
- Permissions: `READ_MEDIA_AUDIO` (33+) / `READ_EXTERNAL_STORAGE` (<=32), `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `INTERNET`. No `MANAGE_EXTERNAL_STORAGE`, no contacts/location.
- `network_security_config`: cleartext disabled.

## Logging
- Release: no message text, phone numbers, file paths with usernames, or tokens in logs; TDLib verbosity 1. Use a `Logger` that strips in release (R8 `-assumenosideeffects` for debug logs).
- Firebase/analytics only if the owner approves; opt-in, no PII.

## Licensing and branding (compliance is part of security review)
- Project license GPL-3.0-or-later. SPDX header on every source file. Credit grammusic-ios and @Haskeptic in the README and About. In-app open-source licenses screen lists TDLib (BSL-1.0), Media3 (Apache-2.0), Vazirmatn (OFL-1.1).
- Never use the GramMusic name, logo, or brand. Never use the Telegram logo or "Telegram" as the product name.

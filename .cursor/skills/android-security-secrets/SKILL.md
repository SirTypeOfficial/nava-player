---
name: android-security-secrets
description: Security for Nava - secret handling (api_id/api_hash, keystore), local.properties and CI secrets, TDLib DB encryption via Android Keystore, exported components, permissions, FileProvider, network security, logging hygiene, and license/branding compliance. Use when touching credentials, manifest, permissions, file sharing, logging, signing, or before any commit/PR.
metadata:
  author: Nava contributors
  license: GPL-3.0-or-later
  inspired-by: android/skills android-permissions-security & android-intent-security (Apache-2.0), OWASP MASVS
---

# Security and secrets

## Secrets (never print, never commit)
- Sources of truth: `local.properties` (git-ignored) on the dev PC, GitHub Actions secrets in CI. Keys: `telegram.apiId`, `telegram.apiHash`, `signing.*`.
- Gradle: read once at configuration → `buildConfigField("int","TG_API_ID", ...)` / `buildConfigField("String","TG_API_HASH", ...)`. Fail the build with a clear message if missing (no defaults, no sample keys).
- `.gitignore` must contain: `local.properties`, `*.jks`, `*.keystore`, `keystore.properties`, `google-services.json` (if ever used), `/secrets/`.
- Agents: never `cat`/`type` `local.properties` or echo env secrets; to check presence use `findstr /c:"telegram.apiId" local.properties >nul && echo present`. Never paste secrets into chat, PRs, issues, logs or commit messages. If a secret leaks, stop and tell the owner (rotation needed).
- Pre-commit: run `gitleaks protect --staged` (if installed) or `git diff --cached | findstr /i "api_hash apiHash BEGIN PRIVATE"`.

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
- Project license GPL-3.0-or-later; keep `LICENSE`, `NOTICE`/credits to GramMusic contributors for any ported logic; in-app open-source licenses screen (TDLib BSL-1.0, Media3 Apache-2.0, Vazirmatn OFL-1.1, etc.).
- Never use the GramMusic name, logo, icons or store screenshots; never the Telegram logo or "Telegram" as product name.

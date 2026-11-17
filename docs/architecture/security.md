# Security

Telegram access follows PLAN section 5. This file is the checklist an implementation ticket must satisfy.

## Credentials

```mermaid
flowchart TD
  Start[App starts]
  Secure{SecureStore has api id and hash?}
  Build{BuildConfig prefill is non-placeholder?}
  Demo[Demo and credential screen only]
  UseSecure[Use SecureStore values]
  UseBuild[Use BuildConfig and offer to save them into SecureStore]
  Start --> Secure
  Secure -->|yes| UseSecure
  Secure -->|no| Build
  Build -->|yes| UseBuild
  Build -->|no| Demo
```

- The user types `api_id` and `api_hash` on the credential screen. Store them with `SecureStore.put`.
- Build-time keys: `TELEGRAM_API_ID` and `TELEGRAM_API_HASH` in a properties file **outside the repository** (Gradle property `nava.telegramProperties`, else env `NAVA_TELEGRAM_PROPERTIES`, else `~/.nava-keys/telegram.properties`) set `BuildConfig` for debug and release. When the file is present the app skips the credential step and goes straight to the phone number. The credential screen stays as an advanced override, and values the user saves there win.
- Debug builds may also use `local.properties` keys `telegram.apiId` and `telegram.apiHash`, or environment variables `TELEGRAM_API_ID` and `TELEGRAM_API_HASH` (these win over the file). Release builds never read the environment or `local.properties`, so a CI secret cannot leak into a release APK.
- Without the file the build still succeeds; the values are `0` and `""` and the user enters keys at runtime. Gradle never prints the values and they are never committed. An `api_hash` inside an APK can be extracted, as with every Telegram client; Telegram treats it as an app identifier, not a password.
- Placeholder BuildConfig is api id `0` and hash `""`.
- CI uses GitHub Actions secrets for instrumented tests that truly need them. Unit tests use the mock and never see a real hash.
- `.gitignore` includes `local.properties`, `*.jks`, `*.keystore`, `google-services.json`, `secrets.properties`, `.env`, `.env.*`, `**/tdlib/`, `**/*.session`.
- A `local.properties.example` with empty values is committed by ticket P0-01. Do not commit a filled one.
- Log redaction covers the hash even if a future bug passes it to a logger. A log line containing 20+ hex characters from a known credential is a test: the redactor replaces the hash with `[redacted]`.

`api_hash` inside an installed APK can be extracted. That is true of every Telegram client. Do not pretend obfuscation is a fix. The rule is that the public git history never contains a real one.

## SecureStore

```kotlin
interface SecureStore {
    suspend fun put(key: String, plaintext: ByteArray)
    suspend fun get(key: String): ByteArray?
    suspend fun delete(key: String)
}
```

Android implementation: AES-GCM via Android Keystore (`AndroidKeyStore`, key alias `nava-secure-v1`, no biometric requirement in MVP). Ciphertext lives in `noBackupFilesDir/secure/{key}.bin`. The Keystore key is not exported.

Keys:

| Key | Content |
|---|---|
| `telegram.apiId` | UTF-8 decimal integer |
| `telegram.apiHash` | UTF-8 |
| `tdlib.key.{accountId}` | 32 random bytes |

iOS later uses Keychain behind the same interface.

Biometric app lock is Phase 3 and wraps the same store. Do not require biometrics to play music in MVP.

## TDLib session

- Directory: `{noBackupFilesDir}/tdlib/{accountId}/`.
- `databaseEncryptionKey` is the 32 bytes from SecureStore, created with `SecureRandom` the first time that account starts. Pass them to `checkDatabaseEncryptionKey`. Do not use an empty key.
- `useSecretChats = false`.
- `dataExtractionRules` exclude the `tdlib` and `secure` directories from cloud backup and device transfer. `android:allowBackup` may stay at the manifest default only if those rules are present. Ticket P0-06 adds the XML. If the rules cannot be expressed for a subdirectory, set `android:allowBackup="false"` for the whole app in MVP and revisit in the Phase 4 backup ticket.
- The process never logs TDLib update JSON at verbosity above debug, and the debug sink strips `phone_number`, `code`, `password`, and `api_hash` fields before printing.

## Logout and wipe

Order, all of it, even if a step fails (log the `NavaError.code` and continue):

1. Pause playback and clear the in-memory queue entries whose copies belong to the account.
2. `TelegramClient.logOut()` then `close()`.
3. Delete `{noBackupFilesDir}/tdlib/{accountId}/`.
4. Delete SecureStore key `tdlib.key.{accountId}`.
5. If the user left "Forget API credentials" checked (default **checked**), delete `telegram.apiId` and `telegram.apiHash`.
6. Delete Room rows for that account: chats, telegram copies, edges that referenced them, then rebuild clusters.
7. Delete telegram artwork and stream files for that account.
8. If "Remove offline downloads" is checked (default **checked**), delete `filesDir/offline/{accountId}/`.
9. Remove playlist items whose pinned copy was deleted.
10. Keep theme, local copies, SAF grants, and the favorites that still point at a local copy.

Local audio files on shared storage are not modified.

## Network

MVP processes:

- TDLib to Telegram's servers.
- Nothing else.

Lyrics can call LRCLIB when Settings, Playback, Lyrics source is Offline + online. The default is Offline only, which makes no lyrics request. The request sends the title, artist, album, and duration, with an 8 second timeout, and no account identifier. The client is `HttpURLConnection`. A result, including a miss for seven days, is cached on the device. iTunes artwork lookup is not implemented.

There is no Nava server.

## Logs and backups of the bugreport kind

- Tag: `Nava`.
- Release: WARN and above.
- Do not attach the TDLib directory to a support bundle.
- Crash text in `foss` stays on device (logcat). `gms` Crashlytics is Phase 4 and must use the same redaction.

## Permissions the manifest may request

| Permission | When |
|---|---|
| `INTERNET` | always |
| `ACCESS_NETWORK_STATE` | always |
| `WAKE_LOCK` | playback |
| `FOREGROUND_SERVICE` | playback |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | playback |
| `POST_NOTIFICATIONS` | runtime, API 33+ |
| `READ_MEDIA_AUDIO` | runtime, API 33+ |
| `READ_EXTERNAL_STORAGE` | max SDK 32 |

Not requested: `MANAGE_EXTERNAL_STORAGE`, `READ_CONTACTS`, `RECORD_AUDIO`, `SYSTEM_ALERT_WINDOW`, `QUERY_ALL_PACKAGES`, `REQUEST_INSTALL_PACKAGES`.

SAF access is a document tree grant, not a permission in this list.

## Supply chain

- TDLib comes from the official repository at the commit in `docs/TDLIB_VERSION.md`, built in CI, OpenSSL 3.x. Do not build while that commit is `PLACEHOLDER`.
- Dependency verification (Gradle dependency lock or a verified catalog) is a Phase 0 ticket. A new Maven coordinate is called out in the PR.
- Hook and CI scripts do not print the environment when it may contain `TELEGRAM_API_HASH`.

# Telegram via official TDLib

Milestone: 0.4.0, in progress. The native library build is running. Android uses official TDLib **1.8.69** through Java/JNI (`org.drinkless.tdlib.TdApi`, `libtdjni.so`). ADR-0002 still records the `td_json` proposal. It is not rewritten.

## Purpose

Play audio the user already has in their own Telegram account, in the same library as on-device music, without a Nava server and without shipping API credentials.

## Screens

- Credentials (S04), phone (S05), code (S06), password (S07)
- Chat and channel import (S08)
- Chat audio (S12)
- Library rows with a Telegram source badge (S09)

QR login and in-app registration are out of this milestone. `authorizationStateWaitRegistration` is an error, not a sign-up form.

## User flows

1. The user enters `api_id` and `api_hash` from their own Telegram application. The app stores them encrypted (Android Keystore). Release builds do not embed them. Debug prefill from `local.properties` may fill the fields on a debug build and never on a release build.
2. The user enters a phone number, then the login code, then the 2FA password if Telegram asks. Errors (invalid code, flood wait) stay on that step. Flood wait disables the submit button until the wait ends.
3. After authorization, Settings > Telegram lists chats and channels (title and type) with toggles. Selected chat ids and the newest imported message id per chat are stored in DataStore. Skipping leaves the set empty and the local library usable.
4. For each selected chat, the app lists audio messages (`searchChatMessages` with the audio filter) and pages them into the library. A later sync stops once it reaches the stored message id. Unchecking a chat removes that chat's copies on the next sync.
5. Play starts a stream from `nava-tg://file/<fileId>`. `TdlibDataSource` calls `downloadFile` at priority 32 from the requested offset and reads the partial file once those bytes exist. Local content URIs still go through `DefaultDataSource`. Bytes the user has not requested are not uploaded anywhere.
6. Imported rows merge into the unified library. L1 dedup treats copies that share the Telegram file unique id as the same file. Hide duplicates (default off) can hide the extra row.
7. Logout logs the TDLib client out, deletes the local TDLib directory, and removes Telegram rows and Telegram favorites. Local files stay.

## Edge cases

- Empty or placeholder credentials open the credential screen. They do not crash.
- Wrong code or wrong password shows a string resource, not the exception text. Logs do not contain the phone, the code, the password, or the hash.
- Flood wait: the button stays disabled for the server interval.
- A chat unchecked on the next sync drops that chat's copies.
- Seek into a range that is not downloaded yet requests that offset and fails with a timeout if the prefix does not arrive (8 seconds, same bound as the data-source ticket). The seek bar shows buffering.
- Two messages with the same file unique id are one L1 group. Different unique ids are not merged by L1 even when the title matches (that is L3, already shipped).
- The app does not send messages, join chats, or download files the user did not play or explicitly save.
- No `.so`, session database, `api_hash`, or `google-services.json` is committed.

## Acceptance criteria

- A fake TDLib client walks phone, code, and password without a socket. Registration state produces the error screen state.
- Credentials round-trip in the secure store. A release selector test does not read debug BuildConfig when the secure store is empty.
- Importing two messages with one unique id yields one visible row when hide is on and two when it is off.
- Unchecking a chat removes its copies on the next sync.
- A test data source returns bytes for a requested offset. A stall past 8 seconds yields the timeout error.
- Logout removes Telegram rows and keeps a local row in the same database.
- User-visible auth errors exist in English and Persian.

## Tests

- Auth reducer table: wait phone, wait code, wait password, ready, flood wait, registration error.
- Secure-store round-trip and the release credential selector.
- `LibraryMergeTest` / dedup: L1 on file unique id, hide on and off.
- `TdlibDataSourceTest`: offset read, priority passed to `downloadFile`, timeout.
- Logout use case with fakes: client logout, directory delete, Telegram rows gone, local row kept.

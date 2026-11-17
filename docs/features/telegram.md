# Telegram via official TDLib

Milestone: 0.4.0, in progress. The native library build is running. Android uses official TDLib **1.8.69** through Java/JNI (`org.drinkless.tdlib.TdApi`, `libtdjni.so`). ADR-0002 still records the `td_json` proposal. It is not rewritten.

## Parked in 0.8.1

`ENABLE_TELEGRAM_SIGN_IN` in `TelegramSignIn.kt` is `false`. Phone login, QR login, custom API keys, and chat or channel selection stay in the source and are not shown. Do not delete that code. The library Telegram section is only files already saved by Telegram apps on the phone. Opening it does not start TDLib.

## Purpose

Play audio the user already has in their own Telegram account, in the same library as on-device music, without a Nava server and without shipping API credentials.

## Screens

- Credentials (S04), phone (S05), code (S06), password (S07)
- Chat and channel import (S08)
- Chat audio (S12)
- Library rows with a Telegram source badge (S09)
- Settings, Sources, for music already saved by Telegram or another client, without signing in

In-app registration is out of this milestone. `authorizationStateWaitRegistration` is an error, not a sign-up form. Sign-in can use a QR code instead of the phone number.

## User flows

1. When the build carries keys from the out-of-repo `~/.nava-keys/telegram.properties` file (see `docs/architecture/security.md` and `docs/telegram.md`), sign-in never shows the `api_id` / `api_hash` form. The first frame is a connecting state, then the phone number, and those keys are sent to TDLib before that frame. Settings > Telegram > Advanced opens the form. Keys saved there replace the built-in ones; clearing them returns to the built-in keys. A build without that file still asks on the sign-in screen. Stored keys stay encrypted (Android Keystore).
2. The user enters a phone number, then the login code, then the 2FA password if Telegram asks. Errors (invalid code, flood wait) stay on that step. Flood wait disables the submit button until the wait ends. On the phone step, **Log in with QR code** calls `requestQrCodeAuthentication` with an empty `otherUserIds` list. TDLib answers with `authorizationStateWaitOtherDeviceConfirmation` and a `tg://login?token=…` link. Nava draws that link as a QR code on the device (black modules on white, quiet zone) and draws it again whenever TDLib sends a new link. The steps on screen are: open Telegram on your phone, Settings, Devices, Link Desktop Device, then scan this code. **Use phone number instead** returns to the phone step; submitting the number calls `setAuthenticationPhoneNumber`, which TDLib accepts in this state. After the other device confirms, the existing password step runs when Telegram asks for 2FA, otherwise the session is ready. An expired QR token and a network failure use the same error line as the other sign-in errors. The link is not written to the log. English and Persian.
3. After authorization, Settings > Telegram lists chats and channels from the main list and the archive. `loadChats` runs until TDLib returns 404, then `getChats` (up to 10,000 ids). Duplicate ids are dropped. The list loads off the main thread, can be filtered by title, and shows a loading state or an error with retry. Selected chat ids and the newest imported message id per chat are stored in DataStore. Skipping leaves the set empty and the local library usable.
4. For each selected chat, the app calls `getChat` (and `loadChats` if that chat is not loaded yet), opens the chat, then lists audio with `searchChatMessages` (`SearchMessagesFilterAudio`, empty query, `fromMessageId` 0 then the previous page's `nextFromMessageId`). It stops on an empty page, `nextFromMessageId` 0, or when a short page has already reached `totalCount`. Documents use `SearchMessagesFilterDocument` and are kept when the MIME is `audio/*`, or when the MIME is missing or `application/octet-stream` and the file name has an audio extension. A stated non-audio type is left out. A forum whose unscoped search is empty is searched once per topic. Sync runs at most two chats at once, resumes from the stored cursor, and on flood wait waits `retry_after` before trying that chat again. A failure keeps tracks already imported and does not move the cursor. The source list shows Syncing, Synced N songs, or an error with Retry, in English and Persian. Chat titles are stored so the library group uses the chat name. Unchecking a chat removes that chat's copies on the next sync.
5. Play starts a stream from `nava-tg://file/<fileId>` only when no local copy is already on the device. Resolution order: the linked local file (a readable path or MediaStore URI), then TDLib's completed local file (`local.is_downloading_completed` and a non-empty path, stored on the row, no new download), then `downloadFile` (priority 32, synchronous false). The stream waits until TDLib's downloaded prefix covers the offset (`downloadOffset` + `downloadedPrefixSize`, or `getFileDownloadedPrefixSize`). The on-disk length is not used for a partial file, because TDLib preallocates. A seek outside the current prefix requests that offset again. The wait defaults to 8 seconds and is configurable on `TdlibDataSource`. Timeout, a file that cannot be downloaded, and a failed download throw a Media3 `DataSourceException` so the player can retry or skip. Closing the data source cancels the wait and the active download. Local content URIs still go through `DefaultDataSource`. Bytes the user has not requested are not uploaded anywhere. Spec: `docs/specs/telegram-downloads-reuse.md`.
6. Imported rows merge into the unified library. Before a download is scheduled, each audio message is matched to a local file of the same size (file name, or title and duration). A strong or probable match stores `telegram_audio.local_copy_id` and dedup keeps one cluster whose preferred copy is the local file. A file already saved by Telegram is tagged `telegram_downloaded` and labeled Telegram (downloaded). L1 dedup still treats copies that share the Telegram file unique id as the same file. Hide duplicates (default on) can hide the extra row. A linked remote row is omitted from the main library list so the local file is the one entry.
7. Music already saved by Telegram is listed without a TDLib session. The Telegram section contains only files under a known client tree, grouped by artist and then album. A folder or chat name is a “From …” chip, not the group title. Ordinary library folders such as `Music/Amir Tataloo`, `Music/CD 1`, and `Music/files` are not Telegram chats. A second copy of the same song (same size and duration, or the same title, artist, and duration) is one row, and the row that stays visible carries the Telegram download badge.

   Supported trees, on internal storage and on an SD card (`/storage/<volume>` and `/mnt/media_rw/<volume>`), for `org.telegram.messenger`, `org.telegram.messenger.web`, and `org.thunderdog.challegram`, plus the other known clients already in `TelegramDownloadLocations.clientPackages`:

   - `Android/media/<package>/Telegram/Telegram Audio`
   - `Android/media/<package>/Telegram/Telegram Documents`
   - `Android/media/<package>/Telegram/Telegram Music`
   - `Android/media/<package>/Telegram` (files saved directly in that folder)
   - `Android/data/<package>/files/Telegram` and every subfolder that holds audio, including Telegram Audio, Documents, and Music
   - `Android/data/<package>/cache`
   - `Music/Telegram`
   - `Download/Telegram` and `Downloads/Telegram`
   - `Download/Telegram Desktop` and `Downloads/Telegram Desktop`
   - the legacy storage-root `Telegram/` folder (`Telegram Audio`, `Telegram Documents`, `Telegram Music`)

   `Android/media` is read from MediaStore when Android has indexed it, with no Shizuku. A `.nomedia` file or a HyperOS scanner that skips another app’s media directory leaves that query empty; an existing storage-access grant of that tree, or Shizuku, still lists it. `Android/data` is not visible to MediaStore. Shizuku’s shell walks it. Nava does not request all-files access.

   Not treated as Telegram: the rest of `Android/data/<package>` (databases, `files/TelegramExtra`), a folder merely named Telegram inside an album (`Music/Amir Tataloo/Telegram`), a loose `Telegram Documents` directory that is not under one of the trees above, `Download` by itself, `DCIM`, and WhatsApp Audio.

   The Shizuku walk is recursive, off the main thread, and capped (depth 16, 40,000 files, four roots at a time). Audio names are `.mp3`, `.m4a`, `.aac`, `.ogg`, `.opus`, `.flac`, `.wav`, and `.wma`. `.mp4` and extension-less files are kept only when a short header sniff says they are audio. Connected with 0 songs means those trees were readable and held no audio. Until Shizuku permission is granted, the card does not say Connected. Granting a folder or Shizuku starts a rescan. If Shizuku stops, songs stay listed and playback asks for Shizuku. Signing in later links a message of the same size and name to that file and does not download it again.
8. Logout logs the TDLib client out, deletes the local TDLib directory, and removes Telegram rows, Telegram favorites, and sync cursors. The same cleanup runs when the session is closed, when TDLib asks for a phone number again, or when stored credentials are gone, including after a process restart. A DataStore flag (`telegram_had_session`) remembers that this install signed in, so a fresh install that never signed in is left alone. Local files stay.

## Edge cases

- Empty or placeholder credentials open the credential screen when the build has no keys. They do not crash. With built-in keys, that screen is only the Advanced override.
- The TDLib client is not created at process start unless this install has saved credentials or has signed in before. The native library is loaded once, from TDLib's own client class, on the first `start`.
- Wrong code or wrong password shows a string resource, not the exception text. Logs do not contain the phone, the code, the password, or the hash.
- Flood wait: the button stays disabled for the server interval.
- A chat unchecked on the next sync drops that chat's copies.
- Seek into a range outside the downloaded prefix requests that offset and fails with a timeout `DataSourceException` if the prefix does not arrive (8 seconds by default). A large on-disk file with a short prefix is not treated as ready. Closing the player cancels the wait. The seek bar shows buffering.
- Chat load stops at 10,000 ids per list after `loadChats` reports that the list is fully loaded. Priority is not lowered for files that are no longer playing; closing the data source cancels the download that was playing.
- Two messages with the same file unique id are one L1 group. Different unique ids are not merged by L1 even when the title matches (that is L3, already shipped).
- The app does not send messages, join chats, or download files the user did not play or explicitly save.
- No `.so`, session database, `api_hash`, or `google-services.json` is committed.

## Acceptance criteria

- A fake TDLib client walks phone, code, and password without a socket. Registration state produces the error screen state.
- QR login walks from the phone step to a link, refreshes that link, then reaches the password step or ready. Use phone number instead returns to `submitPhone`. The encoder returns a non-empty matrix. The log line does not contain the token.
- Credentials round-trip in the secure store. A release selector test does not read debug BuildConfig when the secure store is empty.
- Importing two messages with one unique id yields one visible row when hide is on and two when it is off.
- Unchecking a chat removes its copies on the next sync.
- A read is ready only when the downloaded prefix covers that offset. A stall past 8 seconds yields a timeout the player can retry. Closing the stream cancels the wait.
- Logout, or a closed session after this device had signed in, removes Telegram rows and keeps a local row. A fresh install does not wipe.
- User-visible auth errors exist in English and Persian.

## Tests

- Auth reducer table: wait phone, wait code, wait password, ready, flood wait, registration error, QR link, QR refresh, QR expiry, and a log line with no token.
- `TelegramLoginViewModelTest` and `TelegramLoginScreenTest`: QR request, link refresh, phone fallback, built-in keys still skip the credential form.
- `LoginQrTest`: a sample `tg://login` link encodes to a non-empty matrix with a quiet zone.
- Secure-store round-trip and the release credential selector.
- `LibraryMergeTest` / dedup: L1 on file unique id, hide on and off.
- `TdlibDataSourceTest`: offset read, priority passed to `downloadFile`, timeout.
- Logout use case with fakes: client logout, directory delete, Telegram rows gone, local row kept.

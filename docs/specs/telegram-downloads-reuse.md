# Reuse Telegram downloads

Core rule: if an official Telegram app has already saved a track on this device, Nava plays that file and does not download it again.

Nothing is uploaded. Matching and playback stay on the device.

## Folders

`TelegramDownloadLocations.classify` accepts `/` and `\`, ignores case, and accepts a MediaStore `RELATIVE_PATH`, an absolute `DATA` path, or a SAF document id (`primary:Android/media/...` or a `content://` document URI).

| Path | Client | Folder |
|---|---|---|
| `Android/media/<package>/Telegram/Telegram Audio` | package in the path | Audio |
| same with `Telegram Documents`, `Telegram Files`, `Telegram Music` | package in the path | Documents, Files, Music |
| `<storage>/Telegram/<those folders>` | `org.telegram.messenger` | the matching folder |
| `Download/Telegram` or `Downloads/Telegram` | `org.telegram.messenger` | Download |
| `Download/Nekogram` | `tw.nekomimi.nekogram` | Download |
| `Download/Telegram X` | `org.thunderdog.challegram` | Download |
| any path whose own segment is `Telegram Audio` (and the other three names) | none | that folder |

Known packages: `org.telegram.messenger`, `org.telegram.messenger.web`, `org.telegram.messenger.beta`, `org.telegram.plus`, `org.thunderdog.challegram`, `tw.nekomimi.nekogram`, `nekox.messenger`, `xyz.nextalone.nagram`, `com.exteragram.messenger`. A dotted package under `Android/media/<package>/Telegram/<folder>` is kept even when it is not in that list.

`MyTelegramBackup` and `Download/TelegramBackup` do not match. The segment has to be exactly `Telegram` or one of the folder names above.

A matching local copy is stored as `source_kind = telegram_downloaded`. Playback still uses the MediaStore content URI or the SAF document URI. The bytes are the file already on disk.

## Scoped storage

On Android 11 and later, MediaStore indexes audio under `Android/media/<package>/...`. Nava reads `RELATIVE_PATH` on API 29+ and `DATA` on older releases. Files there with an `audio/*` MIME type are included even when `IS_MUSIC` is 0, which is common for `Telegram Documents`. The library minimum duration still applies. `Android/data` is not readable through MediaStore or SAF. An optional Shizuku source reads the official client's private tree when that app is allowed.

Settings > Library has **Find music downloaded by Telegram**. It opens the existing folder picker with `DocumentsContract.EXTRA_INITIAL_URI` aimed at `primary:Android/media/org.telegram.messenger/Telegram`. The grant is persisted, and the picked folder is added to included folders the same way the include picker works. There is no separate onboarding screen. Settings > Sources also grants `Music/Telegram`, `Download/Telegram`, and an Android/media Telegram folder. A granted tree is walked with `DocumentsContract` off the main thread. Audio is accepted by MIME type or by magic bytes, tagged from the content URI, and stored as `telegram_downloaded` with a `source_id`. Unchanged documents (id, size, last-modified) are not opened again. Playback uses that content URI. `Android/data` is still not granted through SAF. The Shizuku card reads it when Shizuku is connected.

## Matching

`TelegramLocalMatcher.match` compares one `TelegramAudio` with local candidates of the **same size**. A different size never matches.

File names are NFC, lowercased, and compared with the extension's case ignored. A trailing ` (1)` or `_1` (and repeats of those) is stripped from the stem, so `name (1).mp3` and `name_1.mp3` equal `name.mp3`.

| Rule | When | Result |
|---|---|---|
| a | same size and normalized file name | Strong |
| b | same size, duration within 2 seconds, and normalized title and performer equal | Strong |
| c | same size, only one candidate, duration within 2 seconds | Probable |
| d | more than one Strong or Probable row | head-hash tie-break, else the single `telegram_downloaded` row, else Ambiguous (no link) |

The head hash is `fastHash(size, first 64 KiB, empty tail)`. It is used only when both sides have a value. Sync does not have the remote bytes, so it uses the file name and the Telegram-folder preference.

Strong and Probable write `telegram_audio.local_copy_id`. Lookup is `local_audio.size_bytes`, which is already indexed. Schema v5 adds `local_copy_id` and an index on it (`Migration4To5`).

Dedup adds an L1 edge for that link. The preferred copy is the local file. The main library list hides the remote row when it has a link and the query is not scoped to a chat, so one entry remains. Its badge is **Telegram (downloaded)** (`source_telegram_downloaded`, English and Persian).

## Playback

1. Linked local copy: a `content:` URI, or a filesystem path that exists and is readable. No TDLib download.
2. TDLib cache: `getFile` reports `local.is_downloading_completed` and a non-empty path. That path is read. No new download.
3. Otherwise the existing `downloadFile` stream (priority 32, offset, prefix wait).

`TelegramLibrarySync` schedules a download only when `local_copy_id` is empty.

## Privacy

Matching reads size, duration, title, performer, and file name already stored for the library. The head hash is computed from local bytes when a caller supplies them. No hash, path, or audio is uploaded.

## Limitations

- A linked MediaStore URI is not probed for readability. After the file disappears, the next Telegram sync clears the link if the size query no longer returns it.
- `Android/data/org.telegram.messenger` (and the `.web` and `.beta` packages) is readable when Shizuku is running and Nava has its permission. The shell user lists that tree and opens files read-only. Paths outside those folders are rejected. Playback uses an in-app content URI and does not copy the file. Without Shizuku the rest of the library is unchanged, and those tracks stay listed but do not play.
- Adding the Telegram folder to an empty include list limits the next scan to included folders. Leave the include list empty to keep scanning the whole library; MediaStore already sees Telegram audio under `Android/media`.
- Ambiguous matches are not linked, so those tracks can still download.

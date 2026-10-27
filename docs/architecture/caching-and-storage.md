# Caching and storage layout

All paths are under the app's private directories. Nothing the app creates is world-readable. Music the user already had on disk is read in place and is not copied during scan.

## Directory map

```text
{filesDir}/
  artwork/covers-v1/{sha256}.{jpg|png}     final and embedded covers
  artwork/thumbs-v1/{sha256}.jpg           telegram thumbnails
  lyrics/v1/{copyIdSha}.json               phase 3
  offline/{accountId}/{remoteUniqueId}     explicit downloads, phase 3
  exports/                                 m3u and backup zips, phase 3+

{cacheDir}/
  stream/{accountId}/{remoteUniqueId}      evictable playback cache
  coil/                                    image loader disk cache

{noBackupFilesDir}/
  tdlib/{accountId}/                       TDLib database and its files
  secure/                                  only if Keystore needs a wrapped blob
```

`filesDir` and `noBackupFilesDir` are Android APIs. The shared code receives the absolute paths from `androidMain` through a `StoragePaths` data class. It does not call `Context`.

```kotlin
data class StoragePaths(
    val files: String,
    val cache: String,
    val noBackup: String,
)
```

## What goes where

| Data | Place | Evicted? | Backup? |
|---|---|---|---|
| TDLib session and file database | `noBackup/tdlib/{accountId}` | only on logout wipe | no (`dataExtractionRules` excludes it, `allowBackup` does not include it) |
| Encryption key blob | Keystore + `secure/` if needed | logout can delete the blob | no |
| Room database | default Room location (`databases/nava.db`) | uninstall | not in MVP auto-backup. Phase 4 adds a user-driven export |
| DataStore settings | default DataStore location | uninstall | same as Room |
| Stream cache | `cacheDir/stream` | yes, by `CacheLedger` | no, it is cache |
| Explicit offline audio | `filesDir/offline` | only when the user deletes it | no in MVP |
| Artwork | `filesDir/artwork` | LRU at 256 MiB inside the artwork store | no |
| Coil memory | process | yes | no |

Room stays in the default database directory so the framework's open and migration tools work. Do not point Room at `noBackup` unless a ticket says so. Session secrets are the files that must not enter auto-backup, and those are the TDLib directory and the key.

## Stream cache and TDLib files

TDLib already stores downloaded bytes under its database directory. MVP does **not** copy those bytes into `cacheDir/stream`. `TdlibDataSource` reads the path TDLib reports. `CacheLedger` still decides which remote ids are protected.

The ledger's entries are the completed or partial files TDLib holds for audio that **was not** explicitly saved:

- `explicit = false` for playback-driven downloads
- `explicit = true` for Phase 3 "keep offline", which moves or marks the file so eviction skips it
- Protected keys from `DownloadScheduler.playbackProtectedKeys` are never evicted
- Evict oldest `lastAccessEpochMs` first until `sum(bytes) <= streamCacheLimitBytes`
- Then delete through TDLib `deleteFile`, not by raw `File.delete`, so the database stays consistent

If TDLib's file directory cannot be measured, the Android driver sums file lengths under `noBackup/tdlib/{accountId}/files` for audio prefixes only. Do not delete files the ledger did not list.

Default budget is 2 GiB (`DownloadSettings.streamCacheLimitBytes`).

## Artwork

Two stages, matching the product plan:

1. **Thumbnail** (MVP): Telegram photo thumbnail saved under `thumbs-v1`.
2. **Embedded or remote** (Phase 3): embedded tag art, sidecar `cover.jpg` / `folder.jpg`, then iTunes Search. Namespace `covers-v1`.

`Resolver` memory budget for bitmaps is 32 MiB, LRU, cost = byte size. A miss is remembered for the session when the provider says "nothing exists". A thrown error is not remembered. Spec in [`../algorithms/lyrics.md`](../algorithms/lyrics.md) for the shared resolver behavior (artwork uses the same spine).

Keys:

- Thumbnail: `thumb:{accountId}:{remoteUniqueId}`
- Embedded: `embed:{copyId}`
- Remote: `remote:{foldedArtist}:{foldedAlbum}`

Never use the display title alone as a file name.

## Hash files

L2 fast hash reads at most the first 64 KiB and the last 64 KiB. It does not pull a whole FLAC into memory. Implementation reads through `java.io` or Okio in `androidMain` and through a `PrefixReader` interface so the hash function itself stays pure:

```kotlin
fun fastHash(sizeBytes: Long, head: ByteArray, tail: ByteArray): String
```

`commonMain` hashes `head || tail || size` with xxHash64, seed 0, and returns lowercase hex. Test vectors are in the duplicate spec.

## SAF

Persistable URI permission is taken when the user picks a tree and released when they remove that root in Settings. The scan walks with `DocumentsContract` on `Dispatchers.IO`. It skips files under 30 seconds when the duration is known (`LibrarySettings.minDurationMs`). It does not follow symlinks outside the tree.

## MediaStore

Query `MediaStore.Audio.Media` with `IS_MUSIC != 0`. Incremental scan uses `MediaStore.getGeneration` stored in `library_meta`. A generation change, or a `ContentObserver` firing, runs `sync(Observer)`. The observer is registered from the application scope and debounced 2 seconds.

## Logout and cache

Logout deletes `noBackup/tdlib/{accountId}`, the artwork keys for that account, and stream files for that account. It does not delete `filesDir/offline` until the user confirms the wipe checkbox that includes downloads (default on). Local MediaStore files are never deleted by logout. See [`security.md`](security.md).

## Space

If a write throws `ENOSPC`, surface `NavaError.Storage.NoSpace`. The downloads screen (even the MVP placeholder) offers "Clear stream cache", which runs eviction with budget 0, still skipping protected keys of the item that is playing.

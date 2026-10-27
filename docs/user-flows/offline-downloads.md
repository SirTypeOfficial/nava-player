# UF-12 Offline downloads

Phase: MVP streams and shows a simple cache screen. The queue, Wi-Fi-only bulk download, "download all", and offline mode are Phase 3. The scheduler algorithm is specified now and unit-tested in Phase 1 even though the bulk UI is later, because playback already needs the playback lane.

## Flowchart

```mermaid
flowchart TD
  Play[User plays a Telegram track]
  Plan[setPlaybackPlan current and next]
  Lane[Playback lane downloads prefix]
  Hear[Player reads TdlibDataSource]
  Screen[S20 Downloads]
  Clear[Clear stream cache]
  Bulk[Explicit download queue]
  Play --> Plan --> Lane --> Hear
  Screen --> Clear
  Screen --> Bulk
```

`Bulk` is Phase 3.

## Steps

| Step | Detail | Phase |
|---|---|---|
| 1 | Starting a Telegram item submits `Current`. The next queue item is `Next`. Up to 3 further items are `Upcoming` | MVP |
| 2 | Changing the queue calls `setPlaybackPlan`. Non-explicit items that fell out are cancelled. Bytes TDLib already wrote stay so a skip back can resume | MVP |
| 3 | The playing item and the next item can use the reserved lane even when other work exists | MVP |
| 4 | S20 shows stream cache size, the budget (2 GiB), and "Clear stream cache" | MVP |
| 5 | Clear runs eviction with budget 0 except protected keys | MVP |
| 6 | A row that is fully on disk shows the Downloaded badge. Streaming a file to completion counts as downloaded for the badge and for preferred-copy rule 1. It is still evictable until Phase 3 marks it explicit | MVP |
| 7 | Download action on a row, Download all, Wi-Fi only, charging only | Phase 3 |
| 8 | Offline capsule: when `ConnectionState` is offline, browsing stays, and play skips copies that are not local or complete, leaving them in the queue | Phase 3 |
| 9 | "Save into the phone's Music folder" copies bytes out of TDLib and writes tags | Phase 3, and only with the system write request |

MVP never asks the user to pick a download directory.

## Edge cases

- Airplane mode mid-stream: playback continues through the bytes already on disk, then `SourceTimeout` or pause with `Telegram.Offline`. Local files keep playing.
- User clears cache while a track is playing: the playing key is protected, so the song does not die. The next track may need to stream again.
- Budget smaller than one file: the file may exceed the budget while protected. When it stops being protected, eviction may remove it. Do not refuse to play a large file.
- Two accounts are not in the UI. Paths still include `accountId` so a future account does not share a cache key.
- Hashing for L2 runs only after the local bytes exist (local files immediately, Telegram files once the head and tail are on disk). It never starts a second full download just to hash, in MVP.
- FLOOD_WAIT on `downloadFile`: scheduler `didFail` with retryable true.
- Deleted message: `didFail` with retryable false, auto-skip if it was the current item.

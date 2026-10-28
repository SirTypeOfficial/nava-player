# UF-07 Playback and queue

Phase: MVP for play, pause, seek, next, previous, queue, shuffle, repeat, resume, gapless, notification, and lock screen. Speed and pitch are in Settings. Crossfade is off, or 1–12 seconds, in Settings > Audio. Sleep timer and A-B repeat are later. Their buttons are absent, not disabled.

## Flowchart

```mermaid
flowchart TD
  Tap[Tap a track]
  Play[QueueManager.play]
  Service[PlayerController loads the item]
  Hear[Audio and notification]
  Next[Track ends]
  Repeat{Repeat mode}
  Adv[Advance index]
  Stop[Pause at end]
  Tap --> Play --> Service --> Hear --> Next --> Repeat
  Repeat -->|Off| Stop
  Repeat -->|All| Adv --> Service
  Repeat -->|One| Service
```

## Steps

| Step | Detail | Phase |
|---|---|---|
| 1 | Play replaces the queue with the context list and starts at the tapped index. Previous user-queue items are dropped | MVP |
| 2 | Mini player appears as soon as the queue is non-empty | MVP |
| 3 | Play/pause, next, previous on the mini player, Now Playing, and the notification all call `PlayerController` | MVP |
| 4 | Previous: if `positionMs > 3000`, seek to 0. Otherwise skip to the previous item. At index 0 and under 3 seconds, seek to 0 | MVP |
| 5 | Seek bar scrubs. A drag does not write Room on every pixel. Persist on release, and the debounced snapshot covers playhead during playback | MVP |
| 6 | Shuffle toggles `QueueManager.setShuffle`. The current item stays. Upcoming context items are shuffled. User-queue items keep their relative order and stay in the user-queue zone | MVP |
| 7 | Repeat cycles Off, All, One | MVP |
| 8 | Gapless: when `PlaybackSettings.gapless` is true (default), the service sets the next media item as soon as the current one is playing | MVP |
| 9 | Notification is a media session notification with previous, play/pause, next | MVP |
| 10 | Audio focus loss: pause. Transient duck: duck the volume. Regain: resume only if we paused because of a transient loss | MVP |
| 11 | Headset unplug: pause | MVP |
| 12 | Process death: next launch restores the snapshot paused, if resume is on | MVP |
| 13 | Broken item: retry then auto-skip, bounded by queue length (`architecture/errors.md`) | MVP |
| 14 | Play next inserts at the front of the user-queue zone. Add to queue appends at the end of that zone | MVP |
| 15 | Queue sheet S15 supports drag to reorder and swipe to remove. Removing the current item starts the next one. Removing the last item calls `stop` and hides the mini player | MVP |
| 16 | Speed and pitch | Phase 2 |
| 17 | Sleep timer | Phase 2, spec in algorithms and UF-08 |
| 18 | Progressive shuffle for a chat that is still paging | Phase 2 |

Bluetooth and lock-screen controls come from the Media3 session. Do not write a second `MediaSession` compat layer.

## Edge cases

- Play a single track from search: context is that one-item list. Repeat Off stops at the end. Repeat All loops it.
- Shuffle on a one-item queue is a no-op that still shows the shuffle icon as on, if the user turned it on.
- User seeks past the downloaded prefix of a Telegram file: `TdlibDataSource` requests that range and waits up to 8 seconds (ADR-0005). The seek bar shows a buffering indicator.
- MP4/M4A with `moov` at the end: download the tail first, as ADR-0005 says.
- Format ExoPlayer cannot decode: `Playback.Decoder`, auto-skip, row stays in the library. Do not delete it.
- Demo clips play from local assets with the same `PlayerController` path. No special "demo player".
- Queue of 10_000 items: the sheet is paged or uses a lazy list. `QueueManager` may hold the ids in memory; do not load every artwork at once. Preload artwork for the next 5 items only.
- Repeat One plus shuffle: the current item repeats until the user skips. Skip then uses the shuffled order.
- Resume seek: if the saved position is within 2 seconds of the end, start at 0 on the next item instead of replaying the last instant.
- Gapless off: do not set the next item early. A small gap is acceptable.
- Incoming call pauses. After the call, resume only if playback was active before the loss and the loss was transient.

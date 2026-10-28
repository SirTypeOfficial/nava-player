# ADR-0005: Media3 MediaLibraryService

- Status: Proposed
- Date: 2026-10-27
- Deciders: default from `docs/PLAN.md` sections 2.1 and 3, pending product-owner confirmation

## Context

Android playback has to survive the screen turning off, show a notification, handle Bluetooth and headset buttons, and later support Android Auto. Media3 offers `MediaSessionService` and `MediaLibraryService`. Auto and a browse tree require the library service. Starting with the smaller service and migrating later replaces the service class, the manifest entry, and the session callback.

Gapless playback is a P0 requirement. ExoPlayer already supports it when the next item is prepared. Crossfade (two players) is Phase 4 and must not shape the MVP player.

Telegram bytes are not an HTTP URL. A custom `DataSource` reads TDLib's growing local file.

## Decision

- `:android:player` hosts `NavaPlaybackService`, a `MediaLibraryService`, and a single `ExoPlayer`.
- The service is the only object that touches `ExoPlayer`. Everyone else uses `PlayerController`.
- `PlayerController` is implemented in `androidMain` by a binder/session controller. The queue rules live in `commonMain` (`QueueManager`). The service renders the queue it is given.
- Phase 1 notification actions are previous, play/pause, and next, via the Media3 session. Do not add custom actions until Phase 4.
- Phase 1 implements `onGetLibraryRoot` and `onGetChildren` with a minimal tree: root, Songs, and the current queue. Do not add the Android Auto metadata or automotive intent until Phase 4.
- The foreground service type is `mediaPlayback`.
- Streaming uses `TdlibDataSource` and the URI scheme `nava://tg/{accountId}/{copyId}`. Local files use `ContentDataSource` or a file URI. The player does not know which.
- One ExoPlayer instance. Gapless is "set the next media item". Crossfade is an equal-power volume ramp on that player (off, or 1–12 seconds). A second player is not used.
- If the container is MP4/M4A and the `moov` atom is not at the front, the data source downloads the tail (last 1 MiB, or the size TDLib reports) before the player reads. If sniffing is unsure, fall back to downloading the whole file and then play the local path. Playback must not spin forever on a seek into an undownloaded range: wait up to 8 seconds, then surface `Playback.SourceTimeout` and let the auto-skip policy run.

## Options considered

1. **`MediaLibraryService` now (chosen).** Notification, session, and a future browse tree share one class.
2. **`MediaSessionService` now, migrate later.** Less Phase 1 code, a forced migration before Auto.
3. **A third-party player (VLC).** Extra native surface and a second decoder stack. Rejected for MVP. ExoPlayer covers the formats in PLAN section 4.1. An FFmpeg extension is a later flavor only if a real file fails.

## Consequences

- UI tests do not start the real service. They use a fake `PlayerController`.
- Robolectric covers the controller and notification callback where it can. Real background playback is on the human device checklist.
- Reverse the service base class before P1-18. The URI scheme and single-player rule are part of this ADR too.

## Confirmation

The product owner confirms or rejects this ADR. Silence means implement it.

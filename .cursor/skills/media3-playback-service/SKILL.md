---
name: media3-playback-service
description: Media3/ExoPlayer playback for Nava - MediaLibraryService, MediaSession, notification, Android Auto/browse tree, audio focus, gapless/crossfade, queue/shuffle, position restore, and streaming Telegram files through a custom DataSource. Use when touching the player, the service, the queue, notifications, or Telegram audio streaming.
metadata:
  author: Nava contributors
  license: GPL-3.0-or-later
  inspired-by: androidx/media docs & demos (Apache-2.0), android/skills media3-cast-integration (Apache-2.0), maxrave-dev/kotlin-footguns media-playback-footguns (GPL-3.0)
---

# Media3 playback service

Target: Media3 1.11.x stable (check `libs.versions.toml`; do not jump to alpha).

## Architecture
- `NavaPlaybackService : MediaLibraryService` in `app-android`. Owns ONE `ExoPlayer` (or a `ForwardingPlayer` wrapper if crossfade is added later) and ONE `MediaLibrarySession`.
- UI never touches ExoPlayer: it connects with `MediaController` (`MediaController.Builder(ctx, SessionToken(ctx, ComponentName(ctx, NavaPlaybackService::class.java))).buildAsync()`), wrapped by the shared `PlayerController` interface which exposes `StateFlow<PlaybackState>` (current item, isPlaying, position, queue, repeat, shuffle).
- Manifest: `<service android:name=".NavaPlaybackService" android:foregroundServiceType="mediaPlayback" android:exported="true">` with intent-filters `androidx.media3.session.MediaLibraryService` and `android.media.browse.MediaBrowserService`; permissions `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS` (runtime on 13+).
- Notification: let Media3 `DefaultMediaNotificationProvider` build it; customize via `setMediaButtonPreferences` / `CommandButton` (like, shuffle). Do not hand-build a notification.

## Player setup
```kotlin
ExoPlayer.Builder(ctx)
  .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), /* handleAudioFocus = */ true)
  .setHandleAudioBecomingNoisy(true)
  .setWakeMode(C.WAKE_MODE_NETWORK)          // Telegram streaming needs network wake
  .setMediaSourceFactory(DefaultMediaSourceFactory(navaDataSourceFactory))
  .build()
```
- `MediaItem.mediaId` = stable Nava track id (`tg:<chatId>:<messageId>` or `local:<mediaStoreId>`); never a file path. Put title/artist/album/artwork in `MediaMetadata`; artwork as `artworkUri` (content:// via FileProvider for Telegram thumbnails).
- `MediaLibrarySession.Callback`: implement `onGetLibraryRoot`, `onGetChildren` (Recent, Playlists, Artists, Albums, Telegram chats, Local folders), `onAddMediaItems` (resolve ids → playable items; the session may receive items without URIs), `onPlaybackResumption` (return last queue + position for the system "resume" card).

## Telegram streaming DataSource
- `TdlibDataSource : BaseDataSource` resolves `tg://file/<fileId>`: calls `downloadFile(fileId, priority=32, offset, limit=0, synchronous=false)` then reads the growing local file, blocking (with timeout) until `file.local.downloadedPrefixSize` covers the requested range. Respect `DataSpec.position/length`; report `C.LENGTH_UNSET` until size is known. If skill `telegram-downloads-reuse` has linked that message to a file already on the device, play the local URI and do not call `downloadFile`. Do not delete TDLib's cache to force a new download.
- Wrap with `CacheDataSource` only for local-disk caching if TDLib's own cache is disabled - never double-cache. TDLib already stores files; prefer it.
- Offline mode = TDLib file fully downloaded + flagged "keep" in Room.

## Queue, shuffle, restore
- Single writer: all queue mutations go through the service (custom `SessionCommand`s), UI derives the queue from `player.currentTimeline` by mediaId.
- Shuffle index space != timeline index space: use `player.currentMediaItemIndex` with `getNextWindowIndex`; see footgun `queue-index-vs-shuffle-space`.
- Persist queue (ids) + index + position: full save on pause/stop/`onTaskRemoved`, light position save every 5 s while playing (Room or DataStore). Restore in `onPlaybackResumption` and at service start.
- Duplicate-hidden tracks must be filtered before `setMediaItems`, in ONE place (`QueueBuilder`), not per screen.

## Lifecycle
- `onTaskRemoved`: if `!player.playWhenReady || player.mediaItemCount == 0` → `stopSelf()`.
- `onDestroy`: `session.release(); player.release()` in that order. Null references after release.
- Never call `startForeground` manually; Media3 handles it when playback starts from a controller.

## Extras (later phases)
- Sleep timer with fade on a separate gain line (footgun `audio-fade-separate-gain-line`).
- Equalizer/loudness: Media3 `AudioProcessor` or platform `LoudnessEnhancer` per audio session (footguns `media3-custom-audio-processor`, `per-track-loudness-normalization`).
- Cast: android/skills `media3-cast-integration` (install with `android skills add media3-cast-integration` when needed).

## Verification
- JVM tests with `TestExoPlayerBuilder` + `TestPlayerRunHelper` (media3-test-utils, Robolectric) for queue/shuffle/restore logic.
- `PlayerController` fake in shared tests. No manual device poking as acceptance.

Before writing crossfade, focus, queue or restore code, open the matching file in `../vendor/kotlin-footguns/media-playback-footguns/references/`.

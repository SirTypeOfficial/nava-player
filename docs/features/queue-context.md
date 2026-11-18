# Queue context and next-up

Milestone: 0.5.0. Basic play, shuffle, repeat, move, remove, and jump shipped in 0.1.0 (`docs/algorithms/playback-queue.md`, UF-07). This spec is the rest.

## Purpose

Decide which track plays after the current one, let the user insert tracks without replacing the queue, restore that queue after a restart, and apply gapless, crossfade, and loudness as playback options.

## Screens

- Queue sheet (S15). Each queue row opens the track context sheet. Remove, Move up, and Move down are on that sheet only when it was opened from the queue.
- Now Playing overflow (S14) and the mini player
- Playback settings (the full settings surface is 0.8; the next-up rule and sort are available from the queue sheet in 0.5)

## User flows

1. The user plays a track from a list (album, artist, folder, playlist, search hit, chat, or the whole library). That list is the context. Playing replaces the context entries and keeps any rule the user already chose.
2. While the context still has a later entry, advance uses that entry. Shuffle reorders upcoming context entries and does not reorder the user-queue zone.
3. When the user-queue zone and the remaining context are both empty, the next-up rule fills one next track:
   1. **Same context** — the next item in the list that started playback.
   2. **Same folder** — the next audio file in the same directory. For a Telegram copy, the source chat is the folder.
   3. **Same album** — the next track in album order.
   4. **File name** — the next file whose display name sorts after the current one (same folder first, then the rest of the library).
   5. **Whole library** — the next library row under the active sort.
4. **Play next** inserts one track at the front of the user-queue zone (immediately after the current item). **Add to queue** appends to that zone. Neither replaces the context.
5. Sort options are title, artist, album, date added, duration, and file name. Sort changes upcoming context order. It does not reorder the user-queue zone or the already-played history.
6. With resume on, a cold start restores the last queue paused: entries, index, position, shuffle, and repeat. The snapshot is written about every five seconds while playing, on pause, on a track change, and when the playback service is swiped away or destroyed. Playback is prepared at the saved position and stays paused until Play. A file that is gone is left out of the restored queue. If none of the saved files remain, nothing is restored.
7. With gapless on (default), the service sets the already-decided next item while the current item is playing.
8. Crossfade is off by default. The user sets a duration from 0 to 12 seconds in Settings > Audio. 0 disables it. The service keeps one ExoPlayer. The fade is an equal-power volume ramp (outgoing cos, incoming sin), not a second decoder. 0 leaves gapless playback on that playlist.
9. ReplayGain is off by default. Track gain or album gain is applied when the tag exists. Optional loudness normalization runs when the tag is missing. It does not upload audio.

## Edge cases

- Repeat Off and no next track: pause at the end. Repeat All wraps the context. Repeat One repeats the current item until the user skips.
- A one-item context plus Same context behaves like UF-07: Repeat Off stops.
- A Telegram copy has no directory. Folder uses the source chat. If the chat has no later audio, the rule stops when Repeat is Off.
- Removing the current row starts the next one. Removing the last row stops and hides the mini player.
- Resume position within 2 seconds of the end starts at 0 on the next item.
- Gapless and crossfade: the next queue item with the same non-blank album title does not crossfade. A different album, or a missing album title, does. Track numbers are not compared. The first item in the playlist does not fade in.
- Shuffle on a one-item queue does not reorder. The shuffle flag still shows on.
- Queue ids for a large library stay in memory as ids. The sheet does not load every artwork at once.

## Acceptance criteria

- Each next-up rule has a unit test that asserts the chosen copy id, including the empty-next and Repeat Off cases.
- Play next and add to queue match the user-queue zone positions in `docs/algorithms/playback-queue.md`.
- Sort does not move user-queue entries.
- A Room round-trip restores the snapshot, including the rule and sort.
- Gapless on calls `setNext` on a fake player with the decided copy id. Repeat One does not set a different next item. Gapless off does not preload.
- Crossfade duration 0 leaves player volume at the ReplayGain level. A non-zero value is stored and read back, and the pure fade helper returns a multiplier below 1 on the tail (and on the head when a previous item exists).
- A ReplayGain tag applies that gain within 0.1 dB. A missing tag with normalization off changes nothing.
- Rule names, sort names, and the two queue actions have English and Persian strings.

## Queue sheet controls (0.8.0)

Jump to now playing sits on the queue list when the current song is scrolled out of view, inset from the end and above the mini player. Tapping it scrolls that row fully into view and marks it selected. The same button is on Songs, albums, playlists, folders, and Telegram chats. A row that is only partly on screen still counts as off screen.

The queue sheet header has four pills: Shuffle, Repeat (off, all, one), Autoplay, and Stop at end of queue. Autoplay is saved (default on). When it is on, finishing the queue reports that the next-up rule should add one track. Nothing is invented: gapless `setNext` stays empty until that id exists. When Autoplay is off, playback stops at the end of the context. Stop at end of queue is a one-shot for this session: playback stops after the last queued item, including when Repeat is All, and the switch turns off after it fires.

The sheet sections are Now playing, Next in queue (only when that zone has rows), and Continuing from the context name. Continuing from, Save, and Clear sit in one row above the song list, so they are on screen when the sheet opens. Save creates a playlist of the upcoming rows in that visible order, named with the context name. Clear removes the upcoming context rows and leaves the current track, and any user-queue rows, playing. Rows still drag to reorder, swipe to remove, and offer Play next, Add to playlist, Favorite, Remove, and Move up or down. English and Persian.

## Tests

- Extend `QueueManagerTest` for play next, add to queue, and sort stability.
- `NextUpRuleTest` for the five rules, chat-as-folder, and Repeat Off.
- Snapshot round-trip through Room (resume).
- Fake-player test: gapless `setNext`, Repeat One, gapless off.
- `CrossfadeSettingsTest` and `ReplayGainTest` (tag present, tag absent, normalization off).

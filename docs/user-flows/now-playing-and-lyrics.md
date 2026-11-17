# UF-08 Now Playing and lyrics

Phase: MVP is Now Playing without lyrics. Synced lyrics, offset, and tap-to-seek are Phase 3. Sleep timer is Phase 2 and is specified here so the player layout leaves a place for it without showing it early.

## Flowchart

```mermaid
flowchart TD
  Mini[Mini player tap]
  Np[S14 Now Playing]
  Queue[S15 Queue sheet]
  Lyrics[S16 Lyrics]
  Sleep[Sleep sheet]
  Mini --> Np
  Np --> Queue
  Np --> Lyrics
  Np --> Sleep
```

Phase 1 draws Mini and S14 and S15 only.

## Steps

| Step | Detail | Phase |
|---|---|---|
| 1 | Tap the mini player body (not the buttons) opens S14 | MVP |
| 2 | S14 shows artwork, title, artist, source badge, seek bar, elapsed and duration, previous, play/pause, next, shuffle, repeat, favorite | MVP |
| 3 | Swipe down or the down chevron dismisses S14. Playback continues | MVP |
| 4 | Queue button opens S15 | MVP |
| 5 | Favorite toggles UF-09 | MVP |
| 6 | Output switcher is the system media output button from Media3, not a custom device list | MVP |
| 7 | Lyrics button opens S16 | Phase 3 |
| 8 | S16 shows synced lines when `Lyrics.isSynced`, otherwise plain scrolling text | Phase 3 |
| 9 | The active line is the last line whose `timeMs + offsetMs <= positionMs` | Phase 3 |
| 10 | Tap a synced line seeks to that line's time | Phase 3 |
| 11 | Offset control adjusts per-copy `offsetMs` by 100 ms steps, range -10_000 to +10_000 | Phase 3 |
| 12 | Attribution footer: "Lyrics from the file" or "Lyrics from LRCLIB" | Phase 3 |
| 13 | Sleep timer button opens a sheet: minutes presets 5, 15, 30, 60, end of track, end of queue, cancel | Phase 2 |

Artwork is the thumbnail in MVP and crossfades to the final image in Phase 3. There is no vinyl animation in MVP.

## Edge cases

- No artwork: `AlbumCard` placeholder with the preset's primary container color and a note icon.
- Title longer than two lines ellipsizes. A tap on the title block does not need to expand in MVP.
- Lyrics missing: the sheet shows "No lyrics found" and the `.lrc` hint. Offline only never contacts the network. Online mode asks LRCLIB only after the file has no lyrics, and a network failure shows the same empty state with no toast.
- RTL lyrics: `Lyrics.isRtl` from the algorithm aligns the column to the start of the RTL direction even if the app UI is LTR, and the reverse.
- User seeks while lyrics are open: the highlight follows the new position on the next player tick (250 ms).
- Sleep timer fires while S14 is closed: playback pauses, no extra dialog. The mini player shows paused.
- Sleep timer "end of track" while Repeat One is on: pause at the end of this playthrough and do not loop.
- Opening S14 does not restart the track.
- Rotation: S14 is a destination, so it survives rotation. Player state is in the service, not the Activity.

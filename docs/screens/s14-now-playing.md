# S14 Now Playing

- Phase: MVP. Lyrics control is Phase 3. Sleep timer control is Phase 2.
- Route: `NowPlaying`
- Spec: UF-07, UF-08

## Purpose

The full player.

## Entry points

Mini player body. Not the mini player's buttons.

## Layout

```text
+----------------------------------+
| v                          [out] |
|                                  |
|        +----------------+        |
|        |    artwork     |        |
|        +----------------+        |
| Title                            |
| Artist                     [heart]
| [tg badge]                       |
| 1:02 --------o-------- 3:40      |
|         |<   play   >|           |
|     shuffle              repeat  |
|                     [ queue ]    |
+----------------------------------+
```

`[out]` is the system media output button. No lyrics icon in MVP.

## Components

`Artwork`, title, artist, `SourceBadge`, heart, `SeekBar`, transport buttons, shuffle, repeat, queue.

## States

| State | What shows |
|---|---|
| Playing | Pause icon |
| Paused | Play icon |
| Buffering | A progress indicator on the play button, seek bar stays |
| Error | Banner under the badge with Retry |

## Actions

| Action | Result |
|---|---|
| Down | Pop |
| Play/pause, next, previous | `PlayerController` |
| Seek | `seekTo` on settle |
| Shuffle, repeat | Toggles |
| Heart | UF-09 |
| Queue | Opens S15 |
| Tap artist | `Artist` if an id exists |
| Tap title | No-op in MVP |

## Navigation

Pop. Sheet S15. `Artist`.

## RTL

Transport order is mirrored by the layout direction: previous is still "toward the start of the song", so the skip-previous icon stays the icon that points at the start of the timeline, and the row places it at the start edge. Do not swap the meaning of the buttons.

## Accessibility

Time remaining and elapsed are text, not only a bar. Shuffle and repeat expose selected state. Artwork is decorative when the title is beside it.

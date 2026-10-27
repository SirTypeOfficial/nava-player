# S16 Lyrics

- Phase: Phase 3. Do not add the route in the MVP nav graph.
- Route: `Lyrics`
- Spec: UF-08, `algorithms/lyrics.md`

## Purpose

Read plain or synced lyrics and seek by tapping a line.

## Entry points

A lyrics control on S14, Phase 3.

## Layout

```text
+----------------------------------+
| v  Title                         |
|                                  |
| line                             |
| line   <- active, larger         |
| line                             |
|                                  |
| Lyrics from LRCLIB    [-] 0 [+]  |
+----------------------------------+
```

## Components

`LyricsView`, offset stepper, attribution.

## States

Loading, Synced content, Plain content, Empty, Error with Retry.

## Actions

| Action | Result |
|---|---|
| Tap synced line | `seekTo(line.timeMs)` |
| Plus / minus | `setOffset` by 100 ms |
| Retry | `LyricsRepository` reload |

## Navigation

Pop to S14.

## RTL

`LyricsView` aligns by `Lyrics.isRtl`, which can disagree with the app locale. The offset stepper stays in the locale direction.

## Accessibility

The active line is a heading update, polite. Offset buttons are "Lyrics earlier" and "Lyrics later".

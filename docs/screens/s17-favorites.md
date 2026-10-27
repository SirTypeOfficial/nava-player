# S17 Favorites

- Phase: MVP
- Route: `Favorites`
- Spec: UF-09

## Purpose

Play and review hearted songs.

## Entry points

Bottom nav.

## Layout

```text
+----------------------------------+
| Favorites                 [play] |
| rows, newest first               |
|----------------------------------|
| mini player                      |
| Library   Search   Favorites     |
+----------------------------------+
```

## Components

Top bar, play button, `TrackRow` with a filled heart.

## States

Loading, Content, Empty (`empty_favorites_title`).

## Actions

| Action | Result |
|---|---|
| Play | Play the list from the top |
| Tap row | Play from that index |
| Heart | Unfavorite |
| Long-press | S25 |

## Navigation

`NowPlaying`.

## RTL

Play button at the end edge of the app bar.

## Accessibility

Unfavorite is a button on the row, not only a swipe.

# S10 Album

- Phase: MVP
- Route: `Album`
- Spec: UF-05

## Purpose

Show one merged album and play it in album order.

## Entry points

Album grid, track menu "Go to album", search later.

## Layout

```text
+----------------------------------+
| <  Album title                   |
| [ cover ]  Album                 |
|            Artist                |
|            12 songs              |
| [ Play ]                         |
| 1  Title                 3:12 tg |
| 2  Title                 2:58 ph |
+----------------------------------+
```

## Components

Collapsing header is not required. A static header plus `TrackRow` with track numbers is enough. `SourceBadge` per row.

## States

Loading, Content, Error (`NotFound` if the id is gone: "This album is no longer in the library").

## Actions

| Action | Result |
|---|---|
| Play | Play from track 1, context is the album order |
| Tap a row | Play from that index, same context |
| Tap artist name | `Artist` |
| Long-press | S25 |

## Navigation

Back, `Artist`, `NowPlaying`.

## RTL

Track numbers stay at the start. They are LTR numerals in a column of at least 24dp.

## Accessibility

Play is "Play album {title}". Rows include the track number in the description.

# S11 Artist

- Phase: MVP
- Route: `Artist`
- Spec: UF-05

## Purpose

Show every album and track for one merged artist.

## Entry points

Artists tab, album header, track menu.

## Layout

```text
+----------------------------------+
| <  Artist name                   |
| [ Play all ]                     |
| Albums                           |
| [card] [card]                    |
| Songs                            |
| rows                             |
+----------------------------------+
```

No Follow button in MVP.

## Components

Title, primary Play all, horizontal `AlbumCard`s, `TrackRow`s.

## States

Loading, Content, `NotFound`.

## Actions

| Action | Result |
|---|---|
| Play all | All artist tracks, album order then title |
| Tap album | `Album` |
| Tap song | Play within the song list |

## Navigation

Back, `Album`, `NowPlaying`.

## RTL

The horizontal album row reverses with the layout direction.

## Accessibility

The album row is a list. Play all names the artist.

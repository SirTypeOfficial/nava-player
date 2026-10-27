# S25 Track menu

- Phase: MVP
- Kind: Sheet
- Spec: UF-05

## Purpose

Actions for one library row.

## Entry points

Long-press or the overflow icon on `TrackRow`.

## Layout

```text
+----------------------------------+
| Title                            |
| Artist                           |
| Play next                        |
| Add to queue                     |
| Favorite                         |
| Choose version                   |
| Go to album                      |
| Go to artist                     |
+----------------------------------+
```

"Choose version" is hidden when `clusterSize <= 1`. "Go to album" is hidden when there is no album. Favorite reads "Remove from favorites" when the cluster is already a favorite.

## Components

Header text, list items with icons.

## States

Content only.

## Actions

Each row calls the matching use case and dismisses. Go to album and Go to artist dismiss and navigate.

## Navigation

May push `Album`, `Artist`, or open S24.

## RTL

Icons at the start, labels after them.

## Accessibility

The sheet title is the song title. Items are buttons.

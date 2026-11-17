# S25 Track menu

- Phase: MVP
- Kind: Sheet
- Spec: UF-05

## Purpose

Actions for one library row.

## Entry points

Long-press or the overflow icon on `TrackRow`.

## Layout

Bottom sheet. Header: artwork, title, artist, and a blurred artwork backdrop on Android 12 and later. Below that, a scrim stands in for the blur.

```text
+----------------------------------+
| [art] Title                      |
|       Artist                     |
| Play next                        |
| Add to queue                     |
| Add to playlist                  |
| Favorite                         |
| Go to album                      |
| Go to artist                     |
| Go to folder                     |
| Hide from library                |
| Share                            |
| File info                        |
+----------------------------------+
```

Go to album is hidden when the song has no album. Go to artist is hidden when it has no artist. Go to folder is hidden until the folder callback exists (p38). Share is hidden for a Telegram song that is not on the phone. Favorite reads "Remove from favorites" when the song is already a favorite. Opened from the queue, the sheet also lists Remove, Move up, and Move down.

File info shows format, bitrate, size, the path or the Telegram chat, and a source badge.

## Components

Header with artwork, list rows with icons. Each row is at least 48 dp.

## States

Content. Hide shows a snackbar with Undo.

## Actions

Each row runs the matching action and dismisses. File info stays open and shows the details. Go to album and Go to artist dismiss and navigate. Hide removes the song and can be undone from the snackbar. Share sends a local content URI, or a FileProvider URI for a file path.

## Navigation

May push Album, Artist, or the song’s folder. A Telegram song that is not on the phone opens its chat. A hidden or excluded folder shows a snackbar.

## RTL

Icons at the start, labels after them.

## Accessibility

The sheet title is the song title. Each action is a labelled button.

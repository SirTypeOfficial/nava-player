# S15 Queue

- Phase: MVP
- Kind: Sheet over S14
- Spec: UF-07

## Purpose

Show and edit the queue.

## Entry points

S14 queue button.

## Layout

```text
+----------------------------------+
| Queue                       [x]  |
| [Shuffle] [Repeat] [Autoplay]    |
| [Stop at end of queue]           |
| Now playing                      |
| =  Title                         |
| Next in queue                    |
| =  Title                         |
| Continuing from Album            |
| [Save] [Clear]                   |
| =  Title                         |
+----------------------------------+
```

The drag handle is the `=` glyph in the wireframe. User-queue rows show a small "Next up" label. Next in queue is hidden when that zone is empty. Save writes the upcoming rows, in the order shown, as a playlist named after the context. Clear drops upcoming context rows and keeps the current track.

## Components

Sheet, section headers, `TrackRow`, drag handle, dismiss.

## States

Content, or empty if the queue was cleared while open (dismiss the sheet).

## Actions

| Action | Result |
|---|---|
| Tap a row | `jumpTo` |
| Drag | `move` |
| Swipe to dismiss | `removeAt` |
| Close | Hide sheet |

The current row cannot be swiped away without an explicit remove that skips. Swipe on the current row removes it and plays the next, matching UF-07.

## Navigation

Stays on S14.

## RTL

Drag handle at the start edge. Swipe-to-dismiss direction follows Material's RTL behavior.

## Accessibility

Drag and drop has a content description "Reorder". If drag is too hard to expose, an overflow on the row offers Move up and Move down as well. Ship both.

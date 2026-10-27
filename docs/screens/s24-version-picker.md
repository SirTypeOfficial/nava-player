# S24 Version picker

- Phase: MVP
- Kind: Sheet
- Spec: UF-10

## Purpose

See the copies in one cluster and pin the one to show.

## Entry points

S25 "Choose version" when `clusterSize > 1`.

## Layout

```text
+----------------------------------+
| Versions of this song            |
| (o) Phone · FLAC · lossless      |
|     Preferred                    |
| ( ) Telegram · Opus · 160 kbps   |
|     Channel name                 |
+----------------------------------+
```

## Components

Radio rows, source, codec, bitrate or the word lossless, chat or folder name.

## States

Content. If the cluster disappeared, dismiss the sheet.

## Actions

| Action | Result |
|---|---|
| Tap a row | `setManualPreferred` and dismiss |

Playing is separate. This sheet does not start playback.

## Navigation

Dismiss to the caller.

## RTL

Radio at the start edge.

## Accessibility

Radio group. The preferred row's description includes "Preferred".

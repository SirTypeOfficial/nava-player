# S12 Chat audio

- Phase: MVP
- Route: `ChatAudio`
- Spec: UF-04, UF-05

## Purpose

List audio imported from one chat, in message order, newest first.

## Entry points

Chat chip's overflow "Open chat", or a long-press on the chip. A normal chip tap filters S09 and does not push this route. Settings can also list chats and open this route.

The chip's long-press is the MVP entry so a filter tap stays cheap.

## Layout

```text
+----------------------------------+
| <  Chat title                    |
| Channel · 120 songs              |
| rows in message order            |
+----------------------------------+
```

## Components

Top bar, subtitle, `TrackRow`.

## States

Loading, Content, Empty (`empty_chat_audio_title`), Error.

## Actions

Tap plays with this chat as context. Long-press opens S25.

## Navigation

Back to Library.

## RTL

Title direction follows the chat title's first strong character. The subtitle follows the locale.

## Accessibility

The subtitle includes the count.

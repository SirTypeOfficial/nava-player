# S09 Library

- Phase: MVP
- Route: `Library`
- Spec: UF-05, UF-10, UF-14

## Purpose

The home of the MVP. Browse songs, albums, and artists.

## Entry points

End of onboarding, bottom nav, back from details.

## Layout

```text
+----------------------------------+
| Nava            [search] [gear]  |
| Songs   Albums   Artists         |
| [All] [Telegram] [Phone] [Saved] |
| [ chat chips ................ ]  |
| hint banner, if any              |
| art  Title              3:12  .. |
|      Artist     tg  ×2           |
| art  Title              4:01  .. |
|----------------------------------|
| mini player                      |
| Library   Search   Favorites     |
+----------------------------------+
```

## Components

Top app bar, tab row, `FilterChip`s, chat `FilterChip`s, hint banner, `TrackRow` or `AlbumCard` grid, `EmptyState`, `MiniPlayer`, navigation bar.

Albums use a 2-column grid, 3 columns above 600dp width.

## States

| State | What shows |
|---|---|
| Loading | First page only, full-screen loading |
| Content | Tabs and rows |
| Empty | UF-14 copy for the active filter |
| Error | Banner above the list if a previous page is visible, otherwise `ErrorState` |
| Refreshing | Pull-to-refresh indicator. Rows stay |

## Actions

| Action | Result |
|---|---|
| Tap song | `play` with the visible list |
| Tap album | `Album` |
| Tap artist | `Artist` |
| Tap chat chip | Filter. Tap again clears |
| Long-press chat chip | Open S12 for that chat |
| Source chip | Writes `sourceFilter` |
| Search icon | `Search` |
| Gear | `Settings` |
| Long-press row | S25 |
| Hide extras on the banner | Sets the toggle |
| Overflow on a row | Same as long-press |

## Navigation

`Album`, `Artist`, `ChatAudio`, `Search`, `Settings`, `NowPlaying` via the mini player.

## RTL

Tabs scroll on the horizontal axis that Compose mirrors. Chips do too. `TrackRow` internals are in the component spec.

## Accessibility

Tabs are a tab list. The selected source chip is selected in semantics. The banner actions are buttons.

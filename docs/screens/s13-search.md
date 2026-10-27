# S13 Search

- Phase: MVP
- Route: `Search`
- Spec: UF-06

## Purpose

Find songs already in the library.

## Entry points

Bottom nav. Library search icon navigates to this tab rather than pushing a second search.

## Layout

```text
+----------------------------------+
| [ Search titles and artists   x] |
|                                  |
| rows                             |
|----------------------------------|
| mini player                      |
| Library   Search   Favorites     |
+----------------------------------+
```

## Components

Search field, `TrackRow`, `EmptyState`.

## States

| State | What shows |
|---|---|
| Idle | Hint `empty` is not used. Body text: the hint string |
| Loading | A small linear indicator. Previous results stay until the new list arrives |
| Results | Ranked rows |
| No hits | `empty_search_title` |

## Actions

| Action | Result |
|---|---|
| Type | Debounced rank |
| Clear | Back to idle |
| Tap row | Play the result list as context |
| Long-press | S25 |

## Navigation

`NowPlaying`, `Album` and `Artist` only through the track menu.

## RTL

The clear icon is at the end of the field. The query's own direction is automatic.

## Accessibility

The field's name is "Search". Results announce the count when it changes, politely, not on every key.

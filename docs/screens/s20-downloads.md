# S20 Downloads

- Phase: MVP is the cache summary. The job list is Phase 3.
- Route: `Downloads`
- Spec: UF-12

## Purpose

Show how much stream cache is used and let the user clear it.

## Entry points

Settings, Storage.

## Layout

```text
+----------------------------------+
| <  Downloads                     |
| Stream cache                     |
| 340 MB of 2 GB                   |
| [========              ]         |
| [ Clear stream cache ]           |
+----------------------------------+
```

Phase 3 adds a section "Saved offline" with rows and a pause control. Do not draw an empty job list in MVP.

## Components

Title, linear progress for the ratio, button.

## States

| State | What shows |
|---|---|
| Content | The sizes |
| Empty cache | `empty_downloads_title` plus the button disabled |
| Clearing | Button progress |
| Error | `Storage.Io` or `NoSpace` inline |

## Actions

| Action | Result |
|---|---|
| Clear | Evict with budget 0, keep protected keys, then re-read the size |

## Navigation

Back.

## RTL

The progress bar fills from the start edge.

## Accessibility

The progress has a text alternative "340 megabytes of 2 gigabytes", from a string template, not from the bar.

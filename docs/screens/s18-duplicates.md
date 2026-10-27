# S18 Duplicate review

- Phase: Phase 3. Not in the MVP Settings list.
- Route: `Duplicates`
- Spec: UF-10

## Purpose

Inspect clusters, pin a preferred copy, split false matches, and delete a local file through the system.

## Entry points

Settings, once the phase ships.

## Layout

```text
+----------------------------------+
| <  Duplicate songs               |
| L1 · 2 copies                    |
| +------------------------------+ |
| | tg  Title   opus  128 kbps   | |
| | ph  Title   flac  lossless   | |
| +------------------------------+ |
| [ Prefer ] [ Not the same ]      |
| [ Delete phone file ]            |
+----------------------------------+
```

One card per cluster. The current preferred row is labeled Preferred.

## Components

Cluster card, `SourceBadge`, text buttons. Delete is a text button in the error color, only for `MediaStore` or `Saf` copies.

## States

Loading, Content, Empty ("No duplicates"), Error.

## Actions

| Action | Result |
|---|---|
| Prefer | `setManualPreferred` |
| Not the same | `markNotDuplicates` for the pair. If the cluster has more than two copies, the sheet asks which pair |
| Delete phone file | Confirm dialog, then the platform delete request |

## Navigation

Back to Settings.

## RTL

Cards stretch. Buttons wrap and stay at least 48dp tall.

## Accessibility

Each copy is a group named by source and format. Prefer announces the new state.

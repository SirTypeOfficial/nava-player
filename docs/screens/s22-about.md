# S22 About

- Phase: MVP
- Route: `About`
- Spec: UF-13, handbook section 8

## Purpose

Version, license, and credit. No telemetry opt-in in `foss`.

## Entry points

Settings.

## Layout

```text
+----------------------------------+
| <  About                         |
| N                                |
| Nava                             |
| Version 0.1.0                    |
|                                  |
| Nava is free software under      |
| GPL-3.0-or-later.                |
| [ Read the license ]             |
|                                  |
| Portions derived from GramMusic  |
| for iOS, Copyright (C) 2026      |
| GramMusic contributors,          |
| GPL-2.0-or-later.                |
| [ Source repository ]            |
+----------------------------------+
```

The version string comes from `BuildConfig.VERSION_NAME`. The credit sentence matches the handbook word for word.

## Components

Text, two link buttons.

## States

Content only.

## Actions

| Action | Result |
|---|---|
| Read the license | Opens the bundled GPL text in a scrollable destination that is part of this screen, or an `ACTION_VIEW` to a `https://www.gnu.org/licenses/gpl-3.0.html` if offline bundling is the ticket's choice. Bundle the text. The network is not required to read the license |
| Source repository | `ACTION_VIEW` to the GitHub repository URL stored in `BuildConfig`. If the URL is empty, hide the button |

## Navigation

Back. License text pushes a local page.

## RTL

Paragraphs wrap. URLs inside buttons may stay LTR.

## Accessibility

The credit paragraph is text, not an image. Links are buttons with the visible label.

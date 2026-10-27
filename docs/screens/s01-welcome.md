# S01 Welcome

- Phase: MVP
- Route: `Welcome`
- Spec: UF-01

## Purpose

Explain what Nava is and start onboarding. This is not a login screen.

## Entry points

Cold start when `onboarding.completed` is false and no later onboarding flag has been set.

## Layout

```text
+----------------------------------+
| N                                |
| Nava                             |
| Play music from Telegram and     |
| from this phone, in one library. |
|                                  |
| - Your own Telegram API keys     |
| - Files stay on this device      |
| - GPL-3.0, not affiliated with   |
|   GramMusic or Telegram          |
|                                  |
| [ Continue ]                     |
+----------------------------------+
```

## Components

`NavaTheme`, logo monogram text, three bullet rows, primary button.

## States

| State | What shows |
|---|---|
| Content | The layout above. No loading, the screen has no I/O |
| Error | None |

## Actions

| Action | Result |
|---|---|
| Continue | `AudioPermission` |

## Navigation

`AudioPermission`.

## RTL

Bullets use `start` padding. The button is full width.

## Accessibility

The monogram is decorative (`contentDescription = null`). The title "Nava" is a heading. Continue is a button.

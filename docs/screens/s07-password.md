# S07 Two-factor password

- Phase: MVP
- Route: `Password`
- Spec: UF-03

## Purpose

Collect the Telegram cloud password.

## Entry points

`AuthState.WaitPassword`.

## Layout

```text
+----------------------------------+
| Two-step verification            |
| Hint: …                          |
|                                  |
| Password                         |
| [ ••••••••            ] [Show]   |
|                                  |
| inline error                     |
| [ Continue ]                     |
+----------------------------------+
```

Hide the hint row when `hint` is null or blank.

## Components

Password field, show/hide, primary button.

## States

Editing, Submitting, Error (`InvalidPassword`, `FloodWait`, `Telegram.Offline`).

## Actions

| Action | Result |
|---|---|
| Continue | `submitPassword`. Ready goes to import |

## Navigation

`ImportChats`.

## RTL

Password characters are LTR. Hint text uses the locale direction.

## Accessibility

Password autofill content type. Show/hide has a content description that changes with state.

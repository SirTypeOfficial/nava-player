# S05 Phone number

- Phase: MVP
- Route: `Phone`
- Spec: UF-03

## Purpose

Collect an E.164 phone number and start TDLib phone authentication.

## Entry points

S04 save. Logout when credentials remain.

## Layout

```text
+----------------------------------+
| Your phone number                |
| Country                          |
| [ Iran +98                  > ]  |
| Phone                            |
| [ 912 000 0000                 ] |
|                                  |
| inline error                     |
| [ Send code ]                    |
| [ Log in with QR code ]          |
+----------------------------------+
```

## Components

Country row that opens a full-screen list (part of this screen's state, not a new route) with a search field. Phone field. Primary button. Text button.

Country list: a checked-in JSON of English name, native name, ISO code, calling code. Search uses the fold function. No network.

## States

| State | What shows |
|---|---|
| Editing | Send code enabled when the national number has at least 4 digits |
| Sending | Progress on the button, fields read-only |
| Error | Inline `InvalidPhone`, `FloodWait`, `RegistrationNotSupported`, or `Telegram.Offline` |

## Actions

| Action | Result |
|---|---|
| Pick country | Sets dialing prefix |
| Send code | `submitPhone`. On `WaitCode`, go to S06. On `WaitPassword`, go to S07. On `Ready`, go to import |
| Log in with QR code | `requestQrCodeAuthentication`, then the QR step |

## Navigation

`Code`, `Password`, `QrLogin`, or `ImportChats`.

## RTL

The phone field is LTR. Country names follow the locale. The list's search field is at the top.

## Accessibility

Country row is a button. The calling code is part of its text, not color-only.

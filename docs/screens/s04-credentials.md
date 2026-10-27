# S04 API credentials

- Phase: MVP
- Route: `Credentials`
- Spec: UF-03

## Purpose

Collect the user's Telegram `api_id` and `api_hash`.

## Entry points

S03 Sign in. Settings when signed out and the store is empty. Logout when "forget credentials" was checked.

## Layout

```text
+----------------------------------+
| Telegram API                     |
| Create an app at my.telegram.org |
| [ Open my.telegram.org ]         |
|                                  |
| api_id                           |
| [ 1234567                      ] |
| api_hash                         |
| [ •••••••••••••••••••••••••••• ] |
| [ Show ]                         |
|                                  |
| inline error                     |
| [ Save and continue ]            |
| [ Try the demo instead ]         |
+----------------------------------+
```

## Components

Two text fields, show/hide on the hash, primary button, text button, link button.

## States

| State | What shows |
|---|---|
| Editing | Buttons as above. Save disabled until the shape check passes |
| Submitting | Only if we are writing SecureStore. No network yet |
| Error | `InvalidCredentials` or the local shape message under the fields |

## Actions

| Action | Result |
|---|---|
| Open site | `ACTION_VIEW` |
| Show | Toggles hash visibility. Default hidden |
| Save and continue | `SecureStore.put`, then `Phone` |
| Try the demo | Same as S03 demo branch |

Paste is allowed. Trim whitespace. Hash compare is case-insensitive and stored lowercase.

## Navigation

`Phone`, or Library for demo.

## RTL

Fields stretch. Latin hash stays LTR inside the field (`textDirection = Ltr`).

## Accessibility

Hash field is a password field when hidden. The error is announced when it appears (`LiveRegion`).

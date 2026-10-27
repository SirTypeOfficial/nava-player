# S06 Confirmation code

- Phase: MVP
- Route: `Code`
- Spec: UF-03

## Purpose

Enter the Telegram login code.

## Entry points

`AuthState.WaitCode`.

## Layout

```text
+----------------------------------+
| Enter the code                   |
| Sent to +98 ••• •• 12            |
|                                  |
| [ 1 2 3 4 5 ]                    |
|                                  |
| inline error                     |
| [ Continue ]                     |
| [ Resend code ]                  |
+----------------------------------+
```

The masked phone comes from `WaitCode.phoneMasked`. If TDLib does not give a mask, mask all but the last two digits of the number the user typed. Do not show the full number.

## Components

Digit field, primary button, text button.

## States

| State | What shows |
|---|---|
| Editing | Resend disabled for 30 seconds, then enabled |
| Submitting | Progress |
| Error | `InvalidCode` clears digits. `CodeExpired` leaves the field and enables resend. `FloodWait` disables both buttons for N seconds |

## Actions

| Action | Result |
|---|---|
| Continue, or enough digits | `submitCode` |
| Resend | `submitPhone` again with the same number |

Auto-submit only when `codeLength` is known.

## Navigation

`Password` or `ImportChats`.

## RTL

Digits are LTR and grouped left-to-right even in an RTL layout, which is what users expect for codes.

## Accessibility

The field is a number password (obscured optional, default visible because it is a short-lived code). Announce errors.

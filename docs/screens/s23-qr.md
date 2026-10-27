# S23 QR sign-in

- Phase: MVP
- Route: `QrLogin`
- Spec: UF-03

## Purpose

Show a QR code another logged-in Telegram client can scan.

## Entry points

S05 "Use a QR code instead".

## Layout

```text
+----------------------------------+
| Scan with Telegram               |
| Open Telegram on a device that   |
| is already signed in, then       |
| Settings, Devices, Link device.  |
|                                  |
| +------------------------------+ |
| |          QR image            | |
| +------------------------------+ |
|                                  |
| [ New code ]                     |
| [ Use a phone number instead ]   |
+----------------------------------+
```

## Components

QR image generated locally from `AuthState.WaitQr.link`, primary and text buttons.

## States

| State | What shows |
|---|---|
| Loading | A placeholder square until `startQr` returns |
| Content | The image |
| Error | `QrExpired` enables New code. `Telegram.Offline` inline |

## Actions

| Action | Result |
|---|---|
| New code | `startQr` again |
| Use phone | Pop to `Phone` |
| Other device confirms | `AuthState.Ready` navigates to `ImportChats` |

Poll is not a timer we invent: collect `authState`.

## Navigation

`ImportChats` or back to `Phone`.

## RTL

The instructions wrap. The QR square is centered and not mirrored.

## Accessibility

The image's content description is "QR code for Telegram sign-in". The instructions are the text alternative for people who cannot scan: they can switch to the phone flow.

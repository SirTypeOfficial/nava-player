# S23 QR sign-in

- Phase: MVP
- Route: `QrLogin`
- Spec: UF-03

## Purpose

Show a QR code another logged-in Telegram client can scan.

## Entry points

S05 "Log in with QR code".

## Layout

```text
+----------------------------------+
| Scan with Telegram               |
| Open Telegram on your phone →    |
| Settings → Devices →             |
| Link Desktop Device →            |
| scan this code.                  |
|                                  |
| +------------------------------+ |
| |          QR image            | |
| +------------------------------+ |
|                                  |
| QR code refreshed (after a new   |
| link from TDLib)                 |
| [ Use phone number instead ]     |
+----------------------------------+
```

## Components

QR image generated locally from `AuthState.WaitOtherDevice.link`, and a text button back to the phone step.

## States

| State | What shows |
|---|---|
| Loading | A white square until the image is drawn |
| Content | The image. A new TDLib link replaces it and announces the refresh |
| Error | Expired QR and network use the existing error line |

## Actions

| Action | Result |
|---|---|
| Use phone number instead | Back to the phone step. Submit calls `setAuthenticationPhoneNumber` |
| Other device confirms | Password step when Telegram asks, otherwise ready |

Poll is not a timer we invent: collect `authState`.

## Navigation

`ImportChats` or back to `Phone`.

## RTL

The instructions wrap. The QR square is centered and not mirrored.

## Accessibility

The image's content description is "QR code for Telegram login". The instructions are read by TalkBack. A new link announces "QR code refreshed". People who cannot scan use the phone step.

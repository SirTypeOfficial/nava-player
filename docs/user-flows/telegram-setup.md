# UF-03 Telegram setup, logout, and wipe

Phase: MVP. Profile-music edits, report, block, and leave are Phase 3 and are not in this flow.

The user brings an `api_id` and `api_hash` from `https://my.telegram.org/apps` when the build has no keys. A build that includes keys from `~/.nava-keys/telegram.properties` starts at the phone number; custom keys are Settings > Telegram > Advanced (`docs/telegram.md`). Demo mode needs neither.

## Flowchart

```mermaid
flowchart TD
  Start[S04 Credentials]
  Valid{api id and hash look valid?}
  Phone[S05 Phone and country]
  Send[setAuthenticationPhoneNumber]
  Code[S06 Code]
  CheckCode[checkAuthenticationCode]
  Pass[S07 Password]
  CheckPw[checkAuthenticationPassword]
  Ready[AuthState.Ready]
  Import[UF-04 Import]
  Qr[S05b QR]
  Err[Inline error, stay on screen]
  Start --> Valid
  Valid -->|no| Err
  Err --> Start
  Valid -->|yes| Phone
  Phone --> Send
  Send -->|WaitCode| Code
  Code --> CheckCode
  Send -->|error| Err
  CheckCode -->|WaitPassword| Pass
  Pass --> CheckPw
  CheckCode -->|Ready| Ready
  Ready --> Import
  CheckPw -->|Ready| Ready
  CheckPw -->|InvalidPassword| Err
  Phone -->|Use QR| Qr
  Qr -->|confirmed on other device| Ready
```

## Steps

| Step | Screen | Detail | Phase |
|---|---|---|---|
| 1 | S04 | User pastes api id (digits) and api hash (32 hex chars, case-insensitive). Save is enabled only when id &gt; 0 and hash matches `[0-9a-fA-F]{32}` | MVP |
| 2 | S04 | Link button opens `https://my.telegram.org/apps` with `ACTION_VIEW`. If no browser, show the URL so it can be copied | MVP |
| 3 | S04 | "Try demo instead" switches to demo and leaves this stack | MVP |
| 4 | S05 | Country picker sets the calling code. The stored value is E.164. Default country is the device locale region, else US | MVP |
| 5 | S05 | Continue calls `submitPhone`. While waiting, the button shows progress and ignores double taps | MVP |
| 6 | S06 | Numeric code. If `codeLength` is known, auto-submit when that many digits are entered. Resend is visible after 30 seconds | MVP |
| 7 | S07 | Password field, obscure toggle, hint from TDLib if present. The hint is not logged | MVP |
| 8 | Ready | Navigate to import. Do not skip import on first success | MVP |
| 9 | S05 | "Log in with QR code" calls `requestQrCodeAuthentication`. The `tg://login?token=` link is drawn on the device and replaced when TDLib sends a new one. Confirming can ask for the 2FA password. "Use phone number instead" returns to `submitPhone` | MVP |
| 10 | Settings | Log out asks for confirmation and runs the wipe order in `architecture/security.md` | MVP |

Validation of the hash shape is a client-side check so we don't send an obvious typo. TDLib remains the authority: `API_ID_INVALID` maps to `NavaError.Auth.InvalidCredentials`.

## Error map

| TDLib / local condition | Error | UI |
|---|---|---|
| Hash or id fails the shape check | stay on S04, no call | "Check the api id and the 32-character hash." |
| `API_ID_INVALID`, `API_ID_PUBLISHED_FLOOD` | `InvalidCredentials` | Stay on S04 |
| `PHONE_NUMBER_INVALID` | `InvalidPhone` | Stay on S05 |
| `PHONE_CODE_INVALID` | `InvalidCode` | Clear the field, stay on S06 |
| `PHONE_CODE_EXPIRED` | `CodeExpired` | Stay on S06, resend enabled |
| `PASSWORD_HASH_INVALID` | `InvalidPassword` | Stay on S07 |
| `FLOOD_WAIT_N` | `FloodWait` | Disable the primary button for N seconds, show the count |
| `authorizationStateWaitRegistration` | `RegistrationNotSupported` | Explain that Nava does not create Telegram accounts |
| QR link expired | `QrExpired` | The existing error line on the QR step. A new TDLib link replaces the image |
| No network | `Telegram.Offline` | Retry on the same screen |
| User opens demo phone `+15550100` | not an error | Same as Try demo, and a sentence explains that this number is the demo sentinel |

## Logout

| Step | Detail |
|---|---|
| 1 | Settings, Telegram, Log out |
| 2 | Dialog: "Log out and remove this Telegram library from Nava?" |
| 3 | Checkbox "Forget api id and api hash", default on |
| 4 | Checkbox "Remove offline downloads for this account", default on |
| 5 | Confirm runs the wipe list in `architecture/security.md` |
| 6 | Land on S04 if credentials were forgotten, otherwise S05, with onboarding.completed still true so Welcome is not shown again |

Cancel dismisses the dialog and changes nothing.

## Edge cases

- Wrong code three times: TDLib may flood-wait. Show `FloodWait`. Do not add our own lockout.
- App killed on S07: next launch, `start` again, TDLib returns `WaitPassword` or `Ready`. Navigate to that screen even if onboarding is incomplete.
- User submits a second code while the first request is in flight: ignore the second tap.
- Password manager autofill is allowed. The field content type is a password.
- QR rendered with a local encoder. No web request to a QR image host.
- Logging out of demo only clears the demo flag and demo rows. It does not delete `tdlib/`, because demo never created that directory.
- 2FA hint in Persian displays RTL inside the field's supporting text.
- Never put the code or password in an analytics event, even in `gms`.

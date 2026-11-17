# Localization and RTL

MVP languages: English (`values`, source) and Persian (`values-fa`). Phase 4 adds `ar`, `ru`, and `es`. English is the fallback.

## Rules

- Every user-visible string has a resource key. Composables call `stringResource`. Previews may pass raw strings.
- Plurals use plural resources (`cluster_badge` is not a plural; the badge is the times sign plus a number).
- Format numbers with the locale for counts in sentences. The duplicate badge uses the locale's digits.
- Dates, if any MVP screen shows them, use the locale's short date. MVP screens do not show dates.
- Do not concatenate translated fragments. Use one string with arguments: `signed_in_as`.
- Persian copy is a translation a person can read, not a transliteration of the English.
- The app locale follows Settings: System, English, or Persian. Persian forces RTL.
- Layout uses `start` and `end`, `Arrangement.Start`, and padding that is not `left`/`right`. The exception list is in the screen specs (phone field, codes, QR, seek meaning).
- `CompositionLocal` layout direction comes from the locale. Do not set `LayoutDirection.Ltr` on a whole screen.
- `LyricsView` may set direction on its own column from `isRtl`.
- Icons that mean next and previous follow the "start of the song" rule in S14, not "the arrow that points right".
- Mirrored icons: back chevron mirrors. The play triangle does not. The heart does not.

## Pseudolocale

Not required in MVP. The Persian strings being longer than the English ones is the overflow check. Roborazzi RTL uses `values-fa` on S09 and S14.

## MVP string catalog

English is the `values` text. Persian is `values-fa`.

| Key | English | Persian |
|---|---|---|
| `app_name` | Nava | نوا |
| `welcome_title` | Nava | نوا |
| `welcome_body` | Play music from Telegram and from this phone, in one library. | موسیقی تلگرام و گوشی را در یک کتابخانه پخش کنید. |
| `welcome_point_keys` | You bring your own Telegram API credentials. | کلید API تلگرام را خودتان می‌آورید. |
| `welcome_point_files` | Files stay on this device. | فایل‌ها روی همین دستگاه می‌مانند. |
| `welcome_point_license` | Free software under GPL-3.0. Not affiliated with GramMusic or Telegram. | نرم‌افزار آزاد با GPL-3.0. وابسته به GramMusic یا تلگرام نیست. |
| `continue_action` | Continue | ادامه |
| `allow` | Allow | اجازه می‌دهم |
| `not_now` | Not now | حالا نه |
| `audio_perm_title` | Music on this phone | موسیقی روی گوشی |
| `audio_perm_body` | Nava can list songs the phone already indexed. You can add folders later. | نوا می‌تواند آهنگ‌هایی را که گوشی فهرست کرده نشان دهد. پوشه را بعداً هم می‌توانید اضافه کنید. |
| `notif_perm_title` | Lock screen controls | کنترل روی قفل صفحه |
| `notif_perm_body` | Nava shows the song and pause on the lock screen. | نوا نام آهنگ و دکمهٔ توقف را روی قفل صفحه نشان می‌دهد. |
| `try_demo` | Try the demo | نسخهٔ آزمایشی |
| `sign_in_telegram` | Sign in to Telegram | ورود به تلگرام |
| `credentials_title` | Telegram API | API تلگرام |
| `open_my_telegram` | Open my.telegram.org | باز کردن my.telegram.org |
| `api_id` | api_id | api_id |
| `api_hash` | api_hash | api_hash |
| `save_and_continue` | Save and continue | ذخیره و ادامه |
| `try_demo_instead` | Try the demo instead | به‌جای آن، نسخهٔ آزمایشی |
| `credentials_invalid` | Check the api id and the 32-character hash. | شناسه و هش ۳۲ حرفی را بررسی کنید. |
| `phone_title` | Your phone number | شمارهٔ تلفن |
| `send_code` | Send code | فرستادن رمز |
| `use_qr` | Log in with QR code | ورود با کد QR |
| `code_title` | Enter the code | رمز را وارد کنید |
| `code_sent_to` | Sent to %1$s | به %1$s فرستاده شد |
| `resend_code` | Resend code | فرستادن دوباره |
| `password_title` | Two-step verification | تأیید دومرحله‌ای |
| `password_hint` | Hint: %1$s | راهنما: %1$s |
| `qr_title` | Scan with Telegram | با تلگرام اسکن کنید |
| `qr_body` | Open Telegram on your phone → Settings → Devices → Link Desktop Device → scan this code | تلگرام را روی گوشی باز کنید، سپس تنظیمات، دستگاه‌ها، پیوند دستگاه دسکتاپ، و این کد را اسکن کنید. |
| `use_phone` | Use phone number instead | به‌جای آن با شماره تلفن وارد شوید |
| `import_title` | Chats | گفتگوها |
| `import_action` | Import | افزودن |
| `skip_for_now` | Skip for now | بعداً |
| `tab_songs` | Songs | آهنگ‌ها |
| `tab_albums` | Albums | آلبوم‌ها |
| `tab_artists` | Artists | هنرمندها |
| `filter_all` | All | همه |
| `filter_telegram` | Telegram | تلگرام |
| `filter_phone` | On this phone | روی گوشی |
| `filter_saved` | Downloaded | دانلودشده |
| `badge_telegram` | Telegram | تلگرام |
| `badge_phone` | Phone | گوشی |
| `unknown_title` | Unknown title | بدون نام |
| `unknown_artist` | Unknown artist | هنرمند نامشخص |
| `nav_library` | Library | کتابخانه |
| `nav_search` | Search | جستجو |
| `nav_favorites` | Favorites | علاقه‌مندی‌ها |
| `search_hint` | Search titles and artists | نام آهنگ یا هنرمند |
| `settings_title` | Settings | تنظیمات |
| `theme_title` | Theme | پوسته |
| `mode_system` | System | سیستم |
| `mode_light` | Light | روشن |
| `mode_dark` | Dark | تیره |
| `mode_amoled` | AMOLED | سیاه |
| `dynamic_color` | Use device colors | رنگ دستگاه |
| `preset_ink` | Ink | مرکب |
| `preset_ocean` | Ocean | اقیانوس |
| `preset_firuze` | Firuze | فیروزه |
| `hide_duplicates` | Hide duplicates | پنهان کردن تکرارها |
| `dup_hint_title` | Some songs look like copies | بعضی آهنگ‌ها تکرار به نظر می‌رسند |
| `dup_hint_body` | You can hide the extras and keep one copy. | می‌توانید اضافی‌ها را پنهان کنید و یکی را نگه دارید. |
| `dup_hint_hide` | Hide extras | پنهان کردن اضافی‌ها |
| `choose_version` | Choose version | انتخاب نسخه |
| `play_next` | Play next | پخش بعدی |
| `add_to_queue` | Add to queue | افزودن به صف |
| `favorite` | Favorite | علاقه‌مندی |
| `unfavorite` | Remove from favorites | حذف از علاقه‌مندی‌ها |
| `go_to_album` | Go to album | رفتن به آلبوم |
| `go_to_artist` | Go to artist | رفتن به هنرمند |
| `queue_title` | Queue | صف |
| `log_out` | Log out | خروج |
| `log_out_title` | Log out and remove this Telegram library from Nava? | خارج می‌شوید و کتابخانهٔ تلگرام از نوا پاک شود؟ |
| `forget_credentials` | Forget api id and api hash | فراموش کردن شناسه و هش |
| `remove_offline` | Remove offline downloads for this account | حذف دانلودهای آفلاین این حساب |
| `about_title` | About | درباره |
| `license_gpl` | Nava is free software under GPL-3.0-or-later. | نوا نرم‌افزار آزاد است، با مجوز GPL-3.0 یا نسخه‌های بعدی. |
| `credit_grammusic` | Portions derived from GramMusic for iOS, Copyright (C) 2026 GramMusic contributors, GPL-2.0-or-later. | بخش‌هایی از طراحی و الگوریتم از GramMusic برای iOS گرفته شده است، Copyright (C) 2026 GramMusic contributors، مجوز GPL-2.0 یا نسخه‌های بعدی. |
| `empty_library_title` | No songs yet | هنوز آهنگی نیست |
| `empty_library_body` | Add a folder or import Telegram chats. | یک پوشه اضافه کنید یا گفتگوهای تلگرام را وارد کنید. |
| `empty_filter_title` | Nothing in this filter | در این صافی چیزی نیست |
| `empty_search_title` | No matches | نتیجه‌ای نیست |
| `empty_favorites_title` | No favorites yet | هنوز علاقه‌مندی ندارید |
| `empty_favorites_body` | Tap the heart on a song. | روی قلبِ یک آهنگ بزنید. |
| `error_title` | Something went wrong | مشکلی پیش آمد |
| `retry` | Retry | تلاش دوباره |
| `loading` | Loading | در حال بارگذاری |
| `clear_cache` | Clear stream cache | پاک کردن حافظهٔ پخش |
| `add_folder` | Add a folder | افزودن پوشه |
| `resume_playback` | Resume playback | ادامهٔ پخش بعد از باز شدن |
| `gapless` | Gapless | پخش بدون فاصله |
| `min_duration` | Minimum duration | کمترین مدت |
| `cd_back` | Back | بازگشت |
| `cd_play` | Play | پخش |
| `cd_pause` | Pause | توقف |
| `cd_next` | Next | بعدی |
| `cd_previous` | Previous | قبلی |
| `cd_overflow` | More actions | کارهای بیشتر |
| `cd_qr` | QR code for Telegram sign-in | کد QR برای ورود به تلگرام |

Auth errors (`auth.phone`, `auth.code`, `auth.password`, `auth.flood`, `auth.registration`, `tg.offline`) get keys `err_` plus the code with dots replaced by underscores, in the same PR as the screen that shows them. English and Persian both. `err_auth_flood` is `Try again in %1$d seconds` / `پس از %1$d ثانیه دوباره تلاش کنید.` `err_auth_registration` is `This number is not registered. Nava does not create Telegram accounts.` / `این شماره ثبت نشده است. نوا حساب تلگرام نمی‌سازد.`

Keys not in this table and not an `err_` key are a spec change: add the row in the same PR.

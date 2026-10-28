---
name: localization-rtl-persian
description: Persian (fa) and Arabic (ar) localization and RTL for Nava - string resources (Compose Multiplatform resources / Android res), plurals, Vazirmatn font, Persian digits, bidi-safe text with mixed Latin titles, ZWNJ preservation, search normalization. Use when adding user-visible text, fonts, number/date formatting, or search/sort logic over titles.
metadata:
  author: Nava contributors
  license: GPL-3.0-or-later
  inspired-by: Android i18n/RTL guides, Compose Multiplatform resources docs, rastikerdar/vazirmatn (OFL-1.1)
---

# Persian / RTL localization

## Strings
- No hardcoded user-visible text. Shared UI: Compose Multiplatform resources (`composeResources/values/strings.xml`, `values-fa/`, `values-ar/`); Android-only code: `res/values*/strings.xml`.
- Default `values/` is English. `values-fa` stays in parity with it, including plurals and string arrays (`StringParityTest`). RTL and Persian are first-class. Use plurals (`<plurals>`; Persian uses `one`/`other`). Arabic files, if present, are extra and are not a release gate.
- Never concatenate strings; use placeholders (`%1$s`, `%1$d`). Keep placeholders identical across locales (a test parses all locales and compares placeholders).
- Android 13+ per-app language: `res/xml/locales_config.xml` + `android:localeConfig`; in-app picker uses `AppCompatDelegate.setApplicationLocales`.

## RTL
- `android:supportsRtl="true"`. Compose follows `LocalLayoutDirection`; use start/end everywhere (see `jetpack-compose-material3`).
- Mixed-direction text (Persian UI + English song titles): wrap user/metadata strings with `BidiFormatter.getInstance().unicodeWrap(text)` (Android) or Unicode isolates `\u2068...\u2069` (FSI/PDI) in common code. Set `TextStyle(textDirection = TextDirection.Content)` for titles/artists.
- Durations/timecodes always LTR: wrap `03:45` with LRI/PDI (`\u2066...\u2069`).
- Screenshot tests in `fa` locale for every screen.

## Font
- Vazirmatn (SIL OFL-1.1; include license in licenses screen) as variable or static weights 400/500/700 in `composeResources/font`. Typography scale uses it for fa/ar; Latin glyphs are included in Vazirmatn, so one family works for mixed text.
- Slightly larger line height for Persian (lineHeight ≈ 1.5x fontSize for body).

## Numbers and dates
- Use locale-aware formatting: `NumberFormat.getInstance(locale)` on Android → Persian digits ۰-۹ for fa. Setting toggle "Persian digits" (default on for fa).
- Dates: Solar Hijri (Persian calendar) for fa via `android.icu.util.PersianCalendar`/`ICU` on Android (API 24+); in common code use a small `expect fun formatDate(epochMs, locale)`.

## ZWNJ and text normalization
- Preserve ZWNJ (U+200C) in display text and stored metadata - never strip it in `trim()`/sanitizers. Do not replace it with space.
- For SEARCH and DUPLICATE KEYS ONLY: normalize ي→ی, ك→ک, ة→ه, remove tatweel ـ (U+0640) and Arabic diacritics (U+064B-U+065F, U+0670), map Persian/Arabic digits → ASCII, and treat ZWNJ as removable (so "می‌خوام" matches "میخوام" and "می خوام"). Keep the normalizer in `domain` with tests.
- Sorting: `Collator.getInstance(Locale("fa"))` on Android; group Latin and Persian sections separately in the fast scroller.

## Translators
Strings must have `<!-- context -->` comments for ambiguous words (e.g. "Play" as verb vs. noun "Track").

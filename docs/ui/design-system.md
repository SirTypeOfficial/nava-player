# Design system

Module `:shared:ui:designsystem`. Components read tokens. Feature screens do not use raw hex, raw `sp` for a one-off hierarchy, or Material defaults that bypass `NavaTheme`.

## Token flow

```mermaid
flowchart LR
  Settings[ThemeSettings]
  Preset[Preset scheme]
  Dynamic[Dynamic scheme API 31+]
  Amoled[AMOLED surface override]
  Theme[NavaTheme]
  Comp[Components]
  Settings --> Preset
  Settings --> Dynamic
  Dynamic --> Amoled
  Preset --> Amoled
  Amoled --> Theme --> Comp
```

Resolution order:

1. Start from the selected preset.
2. On API 31+ if `dynamicColor` is true, replace color roles with the platform dynamic scheme. Preset is remembered.
3. If mode is AMOLED, force the surface roles listed below to black after step 2.
4. Mode System uses the device dark or light flag. Mode Light and Dark ignore it. Mode AMOLED is dark plus the black override. A stored Dark mode with the black-background flag still forces black, and Settings shows that combination as Black.

`NavaTheme` takes `AppSettings` and, on Android, an optional dynamic `ColorScheme`. The iOS host later passes null for dynamic color.

## Color roles

Every preset defines light and dark. Roles match Material 3: `primary`, `onPrimary`, `primaryContainer`, `onPrimaryContainer`, `secondary`, `onSecondary`, `secondaryContainer`, `onSecondaryContainer`, `background`, `onBackground`, `surface`, `onSurface`, `surfaceVariant`, `onSurfaceVariant`, `surfaceContainerLowest`, `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest`, `outline`, `outlineVariant`, `error`, `onError`, `scrim`.

Preset and accent schemes set `secondary`, `tertiary`, and their containers to the same accent as `primary`, so switches, chips, and segmented buttons share one color. Device colors keeps the platform dynamic scheme.

Fixed accents, same in every preset:

| Token | Hex | Use |
|---|---|---|
| `sourceTelegram` | `#2AABEE` | Telegram badge |
| `onSourceTelegram` | `#062433` | Text on that badge |
| `sourceLocal` | `#5C6B73` | Phone badge |
| `onSourceLocal` | `#FFFFFF` | Text on that badge |

### Ink

| Role | Light | Dark |
|---|---|---|
| primary | `#1B3A4B` | `#9ECAE1` |
| onPrimary | `#FFFFFF` | `#003248` |
| primaryContainer | `#D3E5F0` | `#1B3A4B` |
| onPrimaryContainer | `#0B1E29` | `#D3E5F0` |
| secondary | `#5C5346` | `#D4C4B0` |
| background | `#F7F5F2` | `#121416` |
| surface | `#F7F5F2` | `#121416` |
| onSurface | `#1A1C1E` | `#E2E2E6` |
| surfaceVariant | `#E4E2DE` | `#333538` |
| onSurfaceVariant | `#44474C` | `#C4C6CD` |
| outline | `#74777D` | `#8E9099` |
| error | `#BA1A1A` | `#FFB4AB` |
| onError | `#FFFFFF` | `#690005` |

Dark containers that are not listed use `surface` lifted by the container ladder below.

### Ocean

| Role | Light | Dark |
|---|---|---|
| primary | `#0F5F78` | `#8AD4EA` |
| onPrimary | `#FFFFFF` | `#003543` |
| primaryContainer | `#C5EAF3` | `#0F5F78` |
| onPrimaryContainer | `#042028` | `#C5EAF3` |
| background | `#F4F8F9` | `#101416` |
| surface | `#F4F8F9` | `#101416` |
| onSurface | `#191C1E` | `#E1E3E4` |

### Firuze

| Role | Light | Dark |
|---|---|---|
| primary | `#0E6B5C` | `#8DDEC8` |
| onPrimary | `#FFFFFF` | `#00382F` |
| primaryContainer | `#C4F3E8` | `#0E6B5C` |
| onPrimaryContainer | `#04221C` | `#C4F3E8` |
| background | `#F4F8F6` | `#101413` |
| surface | `#F4F8F6` | `#101413` |
| onSurface | `#191C1B` | `#E1E3E1` |

Unlisted roles for Ocean and Firuze copy Ink's neutrals, then tint `surfaceVariant` 6% toward that preset's primary. The implementation ticket writes the full table into `PresetSchemes.kt` and the contrast test is the acceptance check. If a pair fails, change the hex in that file. Do not weaken the test.

### Container ladder

When a container role has no explicit hex, derive it from `surface` in dark mode by mixing white: lowest 0%, low 4%, container 6%, high 8%, highest 11%. Light mode mixes black at 2%, 4%, 6%, 8%, 10%. Mixing is in the implementation, tested by snapshot of the resulting hex for Ink so it stays stable.

### AMOLED override

`background`, `surface`, and `surfaceContainerLowest` become `#000000`. Other containers stay. `onSurface` stays the dark-scheme color. Do not use pure white body text; `#E2E2E6` on `#000000` passes AA.

### Nava (default)

Dark-first preset. Light mode stays a light surface with the same green, darkened so text passes AA.

| Role | Light | Dark |
|---|---|---|
| primary | `#0B6E3A` | `#1DB954` |
| onPrimary | `#FFFFFF` | `#001F0C` |
| background / surface | `#F6F6F6` | `#121212` |
| onSurface | `#121212` | `#F2F2F2` |
| surfaceContainerLow | ladder | `#1E1E1E` |
| surfaceContainerHigh | ladder | `#2A2A2A` |

`ThemePreset.Nava` is the stored default. Ink, Ocean, Forest, Sunset, Rose, and Lavender are unchanged. Unknown preset ids resolve to Nava. A missing dynamic scheme falls back to Nava.

### Artwork color

When Colors from artwork is on (the default), palette (vibrant, then dominant, then muted) tints the mini player, the Now Playing gradient, and album, artist, playlist, folder, and chat headers. The colour is cached per album id or artwork key. A blurred, darkened cover sits behind those headers; the blur strength is the Artwork blur slider (0..1, default 0.6). Below API 31 the blur is omitted and the dark or light scrim stays. When the switch is off, or there is no artwork, those surfaces stay on the theme surface. `headerContrast` picks the title colour and darkens the gradient until that colour meets WCAG AA (4.5:1) on both the gradient top and the theme surface. `tintKeepingContrast` still mixes the accent into the mini player only as far as `onSurface` meets AA. `readableAccent` keeps the accent for a foreground only when it meets the minimum against the color behind it; otherwise the preset primary is used. Reduce motion is Follow system (default), On, or Off. Follow system is reduced when the animator scale is 0.

## Contrast test

For every preset, including Nava, in light, dark, and AMOLED, these pairs are at least 4.5:1:

- `onSurface` on `surface`
- `onPrimary` on `primary`
- `onPrimaryContainer` on `primaryContainer`
- `onSourceTelegram` on `sourceTelegram`
- `onSourceLocal` on `sourceLocal`

The contrast function is relative luminance, WCAG 2.x. `contrastRatio` lives in `PresetSchemes.kt`. `ContrastTest` checks every built-in scheme, including Nava.

## Typography

| Token | Size / line | Weight | Use |
|---|---|---|---|
| `displayLarge` | 36 / 44 | 900 | Rare display |
| `headlineLarge` | 32 / 40 | 700 | Page title |
| `headlineMedium` | 28 / 36 | 700 | Expanded bar, Now Playing title |
| `headlineSmall` | 24 / 32 | 700 | Section header |
| `titleLarge` | 22 / 28 | 700 | Shelf and screen titles |
| `titleMedium` | 16 / 24 | 700 | Card and row title |
| `bodyLarge` | 16 / 24 | 400 | Paragraphs |
| `bodyMedium` | 14 / 20 | 400 | Compact body |
| `bodySmall` | 13 / 18 | 400 | Subtitles |
| `labelLarge` | 14 / 20 | 700 | Buttons, selected nav |
| `labelSmall` | 12 / 16 | 500 | Badges, timestamps |

`NavaTypography` sets these weights on the platform font. Persian keeps the system Arabic/Persian fallback; no extra font family is bundled in this pass. Do not bundle Bricolage Grotesque or any GramMusic font.

Durations and codes use tabular figures where the font supports them.

## Shape

| Token | Radius at scale 1.0 |
|---|---|
| `extraSmall` | 4 dp |
| `small` | 8 dp |
| `medium` | 12 dp |
| `large` | 16 dp |
| `pill` | fully round |
| `full` | 50% |

`NavaShapes` scales `small`, `medium`, and `large` by `ThemeSettings.cornerScale` (0.5 to 1.5, default 1.0). Compact is 0.5, default is 1.0, rounded is 1.5. The navigation pill and the Search button use `pill`, which stays fully round. Shelf and detail artwork is `small` (8 dp at the default scale). Mini player artwork is `medium` (12 dp at the default scale). Chips and round play buttons are `full`.

## Glass

`NavaGlass` is blur radius, scrim alpha, and border alpha. `ThemeSettings.glassIntensity` is 0 to 1, default 0.6. At 0.6 the shell matches the shipped fill: scrim 0.70, gradient 0.78 to 0.62, border alpha 0.10, blur 16 dp. `glassLayers` picks the paint: API 31 and later use the blur, and earlier releases keep the same translucent scrim with no blur. `NavaTheme` provides `LocalNavaShapes`, `LocalNavaGlass`, and `LocalNavaMotion`.

## Spacing

4 dp grid only: 0, 4, 8, 12, 16, 24, 32, 48. Screen horizontal padding is 16. List row vertical padding is 8. The minimum touch target is 48 dp even when the icon is 24 dp.

## Elevation

Tonal, not shadowed, in MVP. Level 0 is `surface`. Level 1 is `surfaceContainerLow` (mini player). Level 2 is `surfaceContainer` (sheets). Level 3 is `surfaceContainerHigh` (dialogs). Do not add a custom shadow on cards.

## Motion

| Token | Duration |
|---|---|
| `short` / press | 200 ms |
| `emphasized` | 280 ms |
| `medium` | 300 ms |
| `long` | 500 ms |

`NavaMotion` holds these durations, `FastOutSlowIn` as the emphasized easing, and a `reduceMotion` flag from `ThemeSettings` (default off, so the app follows the system). `MotionPressMs` and `MotionEmphasizedMs` in `Motion.kt` stay the same numbers. Emphasized easing is used for accent color. Press scale reads the animated float inside `graphicsLayer` so the scroll list does not recompose. Reduce motion: the flag, or an animator duration scale of 0, makes durations 0 and skeleton placeholders stay a flat color (`skeletonShimmers`).

## Density and later styles

MVP is comfortable density only. Corner scale and glass are `NavaShapes` and `NavaGlass`, not separate components.

## Presets the picker shows

The picker shows Nava, Ink, Ocean, Forest, Sunset, Rose, and Lavender. Nava is the default. Unknown ids resolve to Nava.

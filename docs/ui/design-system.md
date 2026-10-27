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
4. Mode System uses the device dark or light flag. Mode Light and Dark ignore it. Mode AMOLED is dark plus the black override.

`NavaTheme` takes `AppSettings` and, on Android, an optional dynamic `ColorScheme`. The iOS host later passes null for dynamic color.

## Color roles

Every preset defines light and dark. Roles match Material 3: `primary`, `onPrimary`, `primaryContainer`, `onPrimaryContainer`, `secondary`, `onSecondary`, `secondaryContainer`, `onSecondaryContainer`, `background`, `onBackground`, `surface`, `onSurface`, `surfaceVariant`, `onSurfaceVariant`, `surfaceContainerLowest`, `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest`, `outline`, `outlineVariant`, `error`, `onError`, `scrim`.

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

### Artwork color (Phase 4)

Not in MVP. When `useArtworkColor` is true, Now Playing and the mini player may replace `primary` with a color extracted from the artwork, animated over 600 ms. Extraction uses a shared port of a material-color utility or Android `Palette` behind an interface. The result must still pass the AA pairs or the UI keeps the preset primary. MVP ignores the setting.

## Contrast test

For Ink, Ocean, and Firuze, in light, dark, and AMOLED, these pairs are at least 4.5:1:

- `onSurface` on `surface`
- `onPrimary` on `primary`
- `onPrimaryContainer` on `primaryContainer`
- `onSourceTelegram` on `sourceTelegram`
- `onSourceLocal` on `sourceLocal`

The contrast function is relative luminance, WCAG 2.x. It lives in `commonTest`.

## Typography

| Token | Size / line | Weight | Use |
|---|---|---|---|
| `display` | 36 / 44 | 600 | Not used in MVP screens |
| `headline` | 28 / 36 | 600 | Welcome title |
| `title` | 22 / 28 | 600 | Screen titles |
| `titleMedium` | 16 / 24 | 600 | Row title |
| `body` | 16 / 24 | 400 | Paragraphs |
| `bodySmall` | 14 / 20 | 400 | Subtitles |
| `label` | 14 / 20 | 600 | Buttons |
| `labelSmall` | 12 / 16 | 500 | Badges, timestamps |

Latin script uses **Source Sans 3**. Arabic script, including Persian, uses **Vazirmatn**. Pick the font by script of the run, not only by the app locale, so an English UI can show a Persian song title in Vazirmatn. Ship OFL license files next to the font files. Weights 400, 500, 600.

Do not bundle Bricolage Grotesque or any GramMusic font.

Durations and codes use tabular figures where the font supports them.

## Shape

| Token | Radius |
|---|---|
| `extraSmall` | 4 dp |
| `small` | 8 dp |
| `medium` | 12 dp |
| `large` | 16 dp |
| `full` | 50% |

Artwork in MVP is `medium`. Chips are `full`. Buttons are `full`.

## Spacing

4 dp grid only: 0, 4, 8, 12, 16, 24, 32, 48. Screen horizontal padding is 16. List row vertical padding is 8. The minimum touch target is 48 dp even when the icon is 24 dp.

## Elevation

Tonal, not shadowed, in MVP. Level 0 is `surface`. Level 1 is `surfaceContainerLow` (mini player). Level 2 is `surfaceContainer` (sheets). Level 3 is `surfaceContainerHigh` (dialogs). Do not add a custom shadow on cards.

## Motion

| Token | Duration |
|---|---|
| `short` | 150 ms |
| `medium` | 300 ms |
| `long` | 500 ms |

Easing is the Material emphasized easing for expansions and standard easing for color. MVP does not animate a vinyl rotation, a shimmer beyond the loading indicator, or an infinite gradient. Reduce motion: if the platform says animator duration scale is 0, durations become 0.

## Density and later styles

MVP is comfortable density only. Compact density, blur backgrounds, and gradient themes are Phase 4 and must be additional tokens, not forks of the components.

## Presets the picker shows

MVP: Ink, Ocean, Firuze. Dawn, Sunset, Forest, Mono, and Rose are named in `ThemePreset` and are not shown until a Phase 4 ticket fills their hex tables and adds them to S19. Until then their enum value, if it appears in DataStore from a future build, resolves to Ink.

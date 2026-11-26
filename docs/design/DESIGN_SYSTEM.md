# Nava 0.9.0 design system

Source of truth for the 0.9.0 visual redesign. Implementation lives in `:shared:ui:designsystem` and is provided through `NavaTheme`, `MaterialTheme`, and the `LocalNava*` composition locals (`LocalNavaSpacing`, `LocalNavaShapes`, `LocalNavaGlass`, `LocalNavaMotion`, plus color and type from `MaterialTheme`). Screens read those tokens. They do not hardcode dp, sp, colors, shapes, or durations.

This document is the target. `docs/ui/design-system.md` still describes the theme that shipped through 0.8.x (default accent `#1DB954`, presets Ink through Lavender). Later 0.9.0 tasks change the code to match this file. This task does not change Kotlin.

Telegram sign-in stays commented out and hidden. This system does not redesign it. Do not touch branch `feat/m4-telegram`.

## Guidelines adopted

Searches were run from `.cursor/skills/ui-ux-pro-max/scripts/search.py` on 26 November 2026, then checked against `data/motion.csv`, `data/app-interface.csv`, and `data/stacks/jetpack-compose.csv`. Owner notes 8–10 win on palette and on the nine style names.

Adopted:

- **Dark Mode (OLED)** (`--domain style --rtl`, `rtl_level: full`). Deep black for the pure-black OLED switch, high text contrast, minimal glow, visible focus, reduced motion. Performance cost low.
- **Music Streaming color notes** (`--domain color`). Dark audio surfaces, a green play accent, a muted foreground, and an explicit destructive color. The skill hexes (`primary #1E1B4B`, `background #0F0F23`, `accent #22C55E`) are not used. The owner palette below is the default.
- **Design-system checklist** (`"music player dark immersive" --design-system`). Avoid a cluttered player. No emoji icons. Honor reduced motion. Keep focus visible. The marketing-page pattern (hero, social proof, CTA) is a web landing pattern and is not used.
- **Typography search.** Body text at least 16sp with about 1.5 line height, a clear weight hierarchy, and no body text under 12sp. Righteous, Poppins, Syncopate, Space Mono, and Space Grotesk are not bundled. They do not cover Persian, and a second font family costs APK size. Latin and Persian both use the platform sans (Persian falls back to the system Arabic/Persian face). Do not bundle a GramMusic font.
- **Motion** (`--domain ux "motion reduce"`, `data/motion.csv` rows 1, 7, 10, 15, `data/app-interface.csv` rows 23–25). Press feedback 150–200ms on transform and opacity only. Exit faster than enter. Stagger at most about eight items, 30ms apart, and never a long library list. One skeleton loop, stopped off-screen. Reduced motion shows the final state immediately. No parallax on text. Continuous loops only for a loader and the Aurora backdrop.
- **Bottom navigation.** The query `"bottom navigation"` returned web sticky-nav and breadcrumb rows, which do not fit a phone player. A retry, `"bottom tabs"`, found no database row. Adopted instead: `app-interface.csv` row 10 (at most five primary destinations), row 6 (48dp Android targets, not the web 24px or iOS 44pt figure), row 28 (window insets), and the existing product rule that Search is its own round button.
- **Jetpack Compose** (`--stack jetpack-compose`, and the same CSV). Central theme tokens, no hardcoded colors or type, `animate*AsState` / `AnimatedVisibility` in the UI rather than the ViewModel, stable `Lazy` keys, `derivedStateOf` for scroll-linked UI, `contentDescription` and semantics, stateless composables, virtualized lists.
- **App interface.** Icon buttons have names (row 1). Decorative icons are hidden from TalkBack (row 5). Status changes use a polite live region (row 4). At least 8dp between adjacent targets (row 7). Sheets can be dismissed (row 11). Lists over ~50 rows are lazy (row 20). Search input is debounced (row 22). Dynamic type stays on (rows 26–27). Gesture-only actions are not the only path (rows 30–31). Dark text uses semantic tokens (row 29).
- **Glassmorphism** (`rtl_level: full`). Blur 10–20dp, translucent fill, 1dp light border, and a contrast check. On Nava the blur is chrome-only and turns into an opaque scrim below API 31.
- **Bento Box Grid** (`rtl_level: full`). Modular cards, gap 16dp, radius about 24dp, press scale at most 1.02. Home shelves only. The editorial-grid hit is not used (`rtl_level: caveats`).
- **Aurora UI** (`rtl_level: full`). Mesh gradients and a slow 8–12s loop, with text sitting on an opaque or scrimmed surface. Kinetic typography is not used (`rtl_level: caveats`, high accessibility risk).
- **Minimalism** (`rtl_level: full`). One accent, no decorative shadow, type hierarchy, fast 200ms transitions.
- **Retro-Futurism** (`rtl_level: full`, accessibility risk high). Neon-on-dark is allowed only inside that style, and scanlines turn off when motion is reduced. Glitch skew is not used. The skill’s hot-pink `#FF006E` and monospace body are not used.

No verified Fluent 2 or Cupertino row came back from the style search. Those two styles below are Nava interpretations of the owner names, mapped onto the same token fields. Cyberpunk UI and 3D hyperrealism were returned for “dark immersive” and are not styles: glitch and scanlines fail the accessibility bar, and 3D is a high performance cost.

## Principles

1. Playback is the product. Chrome stays short. A control that repeats its icon in a sentence is removed.
2. Every color, radius, space, type style, and duration is a token. Switching style in Settings rebuilds the token set. Components do not branch on a style name except through the variant tokens in this document.
3. Default mood is dark, immersive, quiet, and OLED-friendly. Album art supplies the color in headers. Chrome stays on the neutral palette.
4. Motion confirms a change. It does not block the next tap, and it does not recompose an entire list.
5. English and Persian are both first-class. Layout uses start and end. Persian copy uses ZWNJ where Persian writes it (`می‌شود`, not `می شود`).
6. Song metadata is hostile. Display it only through `DisplayMetadataNormalizer` and Compose `isolate()`.
7. Touch targets are at least 48dp. Text contrast is at least 4.5:1, or 3:1 for large text (18sp and up, or 14sp bold).
8. The system “remove animations” setting forces durations to 0. The in-app intensity slider cannot override that.

## Token layer

Persisted in DataStore with the existing theme settings, extended by later tasks:

| Setting | Values | Default |
|---|---|---|
| Style | the nine ids below | `immersive_audio` |
| Mode | System, Light, Dark, AMOLED | Dark |
| Accent override | optional recolor of `primary` | off (use the style primary) |
| Corner scale | 0.5 – 1.5 | 1.0 |
| Density | Compact 0.85, Comfortable 1.0, Spacious 1.15 | Comfortable |
| Animation intensity | 0, 0.6, 1.0, 1.25 | 1.0 |
| Glass | already persisted as `glassIntensity` | style default below |

Resolution order when the token task lands:

1. Start from the selected style’s dark or light palette.
2. Material 3 style on API 31+ may replace color roles with the dynamic scheme. The chosen style id is still stored.
3. An accent override replaces `primary`. `onPrimary` becomes `#101114` or `#F5F5F5`, whichever reaches 4.5:1 on that fill. If neither does, keep `#20C978`.
4. AMOLED then forces `background` and `surface` to `#000000`. `elevated` becomes `#121214`. `textPrimary` stays `#F5F5F5` (not pure white).
5. Corner scale multiplies `xs`–`xl` radii. `pill` and `full` stay fully round.
6. Density multiplies spacing tokens. It does not change type size, and it does not shrink a touch target below 48dp.
7. Intensity scales motion durations. System remove-animations, or the existing reduce-motion flag, forces durations to 0 after that.

`MaterialTheme` roles for the default dark style:

| Token | Material role | Hex |
|---|---|---|
| `background` | `background` | `#101114` |
| `surface` | `surface` | `#1C1E23` |
| `elevated` | `surfaceContainerHigh` | `#252830` |
| `primary` | `primary` | `#20C978` |
| `onPrimary` | `onPrimary` | `#101114` |
| `secondary` | `secondary` | `#8B5CF6` |
| `onSecondary` | `onSecondary` | `#050508` |
| `accent` | `tertiary` | `#38BDF8` |
| `onAccent` | `onTertiary` | `#101114` |
| `textPrimary` | `onSurface` | `#F5F5F5` |
| `textSecondary` | `onSurfaceVariant` | `#A1A1AA` |
| `divider` | `outlineVariant` | `#303238` |
| `error` | `error` | `#FFB4AB` |
| `onError` | `onError` | `#690005` |
| `scrim` | `scrim` | `#000000` at 60% |

`error` / `onError` are derived Material dark roles. The owner palette has no error hex. The existing contrast test must lock them when the palette is coded. Source badges stay the shipped tokens: `sourceTelegram` `#2AABEE`, `onSourceTelegram` `#062433`, `sourceLocal` `#5C6B73`, `onSourceLocal` `#FFFFFF`.

### Contrast measured on the owner dark hexes

Relative luminance, WCAG 2.x, measured 26 November 2026:

| Pair | Ratio | Use |
|---|---|---|
| `#F5F5F5` on `#101114` | 17.32 | Body text on background |
| `#F5F5F5` on `#1C1E23` | 15.30 | Body text on surface |
| `#F5F5F5` on `#252830` | 13.52 | Body text on elevated |
| `#A1A1AA` on `#101114` | 7.37 | Secondary text on background |
| `#A1A1AA` on `#1C1E23` | 6.51 | Secondary text on surface |
| `#A1A1AA` on `#252830` | 5.75 | Secondary text on elevated |
| `#101114` on `#20C978` | 8.71 | Label on a primary fill |
| `#FFFFFF` on `#20C978` | 2.17 | Fails. Do not put white on the green |
| `#20C978` on `#101114` | 8.71 | Primary as text or icon |
| `#050508` on `#8B5CF6` | 4.81 | Label on a secondary fill |
| `#FFFFFF` on `#8B5CF6` | 4.23 | Fails for body text |
| `#8B5CF6` on `#101114` | 4.46 | Fails 4.5:1. Large text only (passes 3:1) |
| `#8B5CF6` on `#252830` | 3.48 | Large text only. Not small labels on cards |
| `#101114` on `#38BDF8` | 8.81 | Label on an accent fill |
| `#FFFFFF` on `#38BDF8` | 2.14 | Fails. Do not put white on the accent |
| `#38BDF8` on `#101114` | 8.81 | Accent as text or icon |

`secondary` is a fill, a large graphic, or a non-text mark. It is not a small label color on `background`, `surface`, or `elevated`.

### Light counterpart

The owner specified the dark palette. Light mode keeps the same primary fill and swaps neutrals so text still has a dark-on-light pair. These neutrals are derived, and the implementation contrast test is the acceptance check (same rule as `docs/ui/design-system.md`):

| Token | Light hex |
|---|---|
| `background` | `#F4F5F7` |
| `surface` | `#FFFFFF` |
| `elevated` | `#E7E8EC` |
| `textPrimary` | `#101114` |
| `textSecondary` | `#3F3F46` |
| `divider` | `#D4D4D8` |
| `primary` fill | `#20C978` with `onPrimary` `#101114` |
| `primary` as text on a light surface | `#0B6E3A` (the shipped light Nava primary) |
| `secondary` / `onSecondary` | `#8B5CF6` / `#050508` |
| `accent` / `onAccent` | `#38BDF8` / `#101114` |

Accent used as text on a light surface needs a darker candidate, starting at `#0369A1`, accepted only when the contrast test shows at least 4.5:1. Other styles reuse these light neutrals and apply their own shape, motion, and variant deltas. Material 3 in light mode uses the dynamic light scheme on API 31+.

### Artwork color

Unchanged in spirit from the shipped theme. When colors-from-artwork is on, the header and the Now Playing backdrop sample the cover (vibrant, then dominant, then muted) and cache it per artwork key. `headerContrast` darkens that gradient until the title color meets 4.5:1. Below API 31 the blur radius is 0 and the scrim stays. With no artwork, the header uses `elevated`. A missing artist is an empty subtitle, never “Unknown artist”.

## Nine styles

Each style sets token deltas on top of Immersive Audio. Component variant names are the switch the composables read.

### 1. Immersive Audio (`immersive_audio`) — default

The base palette, type, spacing, and motion in this document. Variants: `SlimBar`, `CompactRow`, `ArtGradient` header, `OpaqueSheet`, `SoftCircle` buttons. Corner scale 1.0. Density comfortable. Glass intensity 0 on the navigation bar and on rows. The header is a scrimmed artwork gradient, not a blurred list. Glow is a 12% primary wash behind the play circle only. Shadow elevation 0 (tonal surfaces).

### 2. Material 3 (`material3`)

Dynamic color on API 31+. Without a dynamic scheme, map the Immersive Audio roles into the Material 3 scheme and use tonal surface containers. Shadow elevation 0. Glass intensity 0. Standard Material emphasized easing. No extra glow. The navigation bar stays the slim 56dp bar; the selected state uses a tonal indicator pill 32×32dp behind the icon instead of a 3dp rule. Radii: small 8, medium 12, large 16.

### 3. Fluent 2 (`fluent2`)

No style-search row. Interpretation, on the owner neutrals: radii 4 / 4 / 8, hairline 1dp `divider` stroke on cards and the sort sheet, density compact, shadow elevation 2dp on cards and 8dp on sheets. Press feedback is an opacity change to 0.88 with scale 1.0 (a reveal, not a bounce). Springs use damping ratio 1.0. One accent (`primary`). Secondary stays available for non-text marks only.

### 4. iOS / Cupertino-style (`cupertino`)

No style-search row. Interpretation: grouped inset lists (row fill `surface`, screen fill `background`, 16dp horizontal inset, 24dp between groups), large radius 16, sheet radius 24, collapsing large title. Navigation bar may blur at glass intensity 0.6 on API 31+ and is solid `surface` below that. Swipe snap-back and the sheet use a spring (damping 0.86, stiffness 320). Platform font. Directional icons mirror.

### 5. Liquid Glass (`liquid_glass`)

Skill glassmorphism: blur 16dp, fill alpha 0.15, border alpha 0.20, 1dp border. Applied only to the navigation bar, mini player, sheets, and dialogs. Rows stay opaque, because a blurred row in a 6,000-song list will not hold 60fps. Below API 31, `glassLayers` already drops the blur and keeps an opaque `elevated` fill at alpha 1. Text sits on that scrim, and the scrim must still meet the contrast table. Radius large 20. At most one live blur on screen.

### 6. Dark Minimalism (`dark_minimal`)

Skill minimalism, kept dark: radius 0 on cards, sheets, and rows. `pill` and `full` stay round so play, shuffle, and search remain circles. Shadow none. Chrome uses `primary` only; `secondary` and `accent` are absent from navigation and buttons. Header is flat `elevated` (no artwork gradient). Density spacious (spacing × 1.15). Motion is a 200ms tween with no spring overshoot.

### 7. Aurora Gradient / Mesh (`aurora`)

Skill Aurora: the Now Playing backdrop and the expanded header blend `primary`, `secondary`, and `accent` in a mesh. A 10s loop runs on the Now Playing backdrop only. The loop pauses when the player is not visible, when the app is backgrounded, and when motion is reduced (static mesh, final frame). List surfaces stay the opaque neutrals so the measured contrast pairs still hold. No animated type.

### 8. Bento Grid (`bento`)

Skill bento, `rtl_level: full`: Home shelves become modular cards, gap 16dp, radius 24dp, press scale at most 1.02. Spans vary (a continue-listening card may be wide; a pinned folder stays a compact tile). Songs, albums, artists, folders, and playlists stay `CompactRow`. This style does not restore a two-column album grid. The grid mirrors in RTL. The editorial-magazine layout is not used.

### 9. Retro-Futurism (`retro`)

Skill retro-futurism, with the high accessibility risk contained. `background` `#0A0A12`. `primary`, `secondary`, and `accent` stay the owner hexes (they are the neon). Radius 4. Play uses a 1dp `primary` stroke. A scanline overlay at 8% opacity is allowed on Now Playing only, and it is off when motion is reduced. No glitch transform, no monospace body (Persian body stays the platform face). Durations and counts may use tabular figures. Directional motion still mirrors.

## Type scale

Platform sans. No bundled family. Weights 400, 500, and 700. `fontScale` stays enabled. Layouts must still work at font scale 1.3: rows grow, the navigation bar may drop visible labels and keep content descriptions, and nothing clips a touch target.

| Token | sp / line | Weight | Use |
|---|---|---|---|
| `display` | 32 / 40 | 700 | Now Playing title only |
| `headline` | 24 / 32 | 700 | Expanded header title |
| `title` | 20 / 28 | 600 | Screen title |
| `titleCompact` | 16 / 24 | 600 | Row title |
| `body` | 16 / 24 | 400 | Settings and paragraphs |
| `bodyCompact` | 14 / 20 | 400 | Row subtitle |
| `label` | 12 / 16 | 500 | Badges, nav labels, meta. Floor. Nothing smaller |

Map onto the existing `Typography` slots when the token task lands (`display` → `headlineLarge`, `headline` → `headlineSmall`, `title` → `titleLarge`, `titleCompact` → `titleMedium`, `body` → `bodyLarge`, `bodyCompact` → `bodyMedium`, `label` → `labelSmall`). The shipped 36sp black display style is retired for 0.9.0 screens.

## Spacing and density

4dp grid, from the existing `NavaSpacing` names. Density multiplies every step except `touch`.

| Token | Comfortable | Compact × 0.85 | Spacious × 1.15 |
|---|---|---|---|
| `xs` | 4 | 4 | 4 |
| `sm` | 8 | 8 | 8 |
| `md` | 12 | 12 | 12 |
| `lg` | 16 | 12 | 20 |
| `xl` | 24 | 20 | 28 |
| `xxl` | 32 | 28 | 36 |
| `touch` | 48 | 48 | 48 |

Screen horizontal padding is `lg`. Gap between two adjacent hit targets is at least `sm`. Compact rounds to the 4dp grid and never goes below 4.

## Shape

Base radii at corner scale 1.0. Scale multiplies `xs` through `xl`.

| Token | dp | Use |
|---|---|---|
| `xs` | 4 | Strokes, retro and Fluent corners |
| `sm` | 8 | Row artwork |
| `md` | 12 | Mini-player artwork, cards in the default style |
| `lg` | 16 | Sheets in the default style, header art |
| `xl` | 24 | Bento cards, Cupertino sheets |
| `pill` | fully round | Search button, nav indicator ends |
| `full` | 50% | Play, shuffle, overflow hit circle |

`NavaShapes.small/medium/large` remain the code names for `sm` / `md` / `lg`.

## Elevation

Tonal by default (a surface step, not a drop shadow).

| Level | Surface | Use |
|---|---|---|
| 0 | `background` | Screen |
| 1 | `surface` | Lists |
| 2 | `elevated` | Mini player, navigation bar, cards |
| 3 | `elevated` + scrim | Sheets and dialogs |

Shadow elevation is 0 in Immersive Audio, Material 3, Dark Minimalism, Aurora, and Liquid Glass. Fluent uses 2dp / 8dp as specified above. Retro uses a 1dp stroke instead of a shadow.

## Motion

One spec. `NavaMotion.durationMs` applies intensity, then returns 0 when `reduceMotion` is true or the animator duration scale is 0. Animation stays in composables (`graphicsLayer`, `animate*AsState`, `AnimatedVisibility`). ViewModels do not animate. Scroll-linked UI uses `derivedStateOf` so the list does not recompose per frame.

| Token | ms at intensity 1.0 | Easing | Notes |
|---|---|---|---|
| `press` | 150 | standard decelerate | Scale 0.96 on `graphicsLayer`, or opacity 0.88 in Fluent |
| `short` | 200 | enter decelerate | Fades, icon swaps, nav indicator |
| `exit` | 180 | accelerate | Always shorter than the matching enter |
| `medium` | 280 | `FastOutSlowIn` | Sheets, header settle, like |
| `long` | 400 | decelerate | Cap for a route transition. Do not block navigation on it |
| `stagger` | 30 | decelerate | At most the first eight newly revealed items. Library lists do not stagger |
| `skeleton` | 1400 loop | in-out sine | One loop per placeholder group. Static color when motion is reduced. Pause off-screen |
| `snackbar` | 4000 | — | Visible time, not a motion curve |

Springs, used instead of a tween where noted:

| Spring | Damping | Stiffness | Use |
|---|---|---|---|
| `press` | 1.0 | 800 | Default press. No bounce |
| `snap` | 0.82 | 400 | Mini-player swipe release |
| `sheet` | 0.86 | 320 | Cupertino sheet and swipe only |

Intensity 0.6 multiplies tween durations by 0.6 and uses damping 1.0. Intensity 1.25 multiplies tweens by 1.25 and must still keep `long` at or below 500ms. Intensity 0 matches reduce-motion. A spring is skipped (snap to the end value) whenever durations are 0.

Do not animate width, height, or padding on list rows. Do not pin more than the one collapsing header. Do not run a decorative loop on a row.

## Micro-interactions

| Interaction | Behavior |
|---|---|
| Press | `press` scale or Fluent opacity. The list item’s scroll state does not recompose. |
| Play / pause | Icon crossfade, `short`. The button stays in place. |
| Like | Heart scales 1 → 1.12 → 1 and takes `primary`, over `medium`. Scale is skipped when motion is reduced. The control still changes color. |
| Mini-player swipe | The artwork translates with the finger on `graphicsLayer`. Transport buttons and the cover stay visible. Past 30% of the width, the gesture commits; otherwise `snap` returns it. The incoming cover is visible during the drag. |
| Collapsing header | Height and title position come from the list scroll offset. Artwork parallax is at most 16dp and is 0 when motion is reduced. |
| Navigation indicator | Slides along the bar in `short`. In RTL it travels on the mirrored axis. |
| Sheet | Enters in `medium`, exits in `exit`. Scrim is `scrim`. Drag down dismisses. |
| Snackbar | Enters in `short`. Dismisses after `snackbar` and also when the destination changes. A new message replaces the current one. |
| Skeleton | One shared shimmer. Off when motion is reduced. |
| Aurora loop / retro scanline | Only the surfaces named in those styles, and only while that screen is visible. |
| Row insert or delete | `animateItem` on that key only. |

Swipe direction for the mini player follows the layout, and it matches the owner’s physical directions in LTR: dragging toward the start edge goes to the next track, dragging toward the end edge goes to the previous track. In LTR that is left = next, right = previous. In RTL it mirrors.

## Components

### Bottom navigation

Three tabs — Home, Library, Folders — plus a separate Search button. That is four controls, under the five-item cap. Search is not a fourth equal tab and does not open a heavy page.

- Bar content height 56dp, plus the navigation-bar inset. Content lists pad their bottom by the bar height plus the mini player, so the bar never covers a row.
- Icon 24dp inside a 48dp target. Label uses `label` (12sp), one line. At font scale 1.3 the label may hide; the content description stays.
- Selected tab: `primary` icon and a 32×3dp `primary` rule (Material 3 style uses the tonal indicator instead). Unselected: `textSecondary`.
- Search: 40dp circle inside a 48dp target, `pill`, `primary` fill, `onPrimary` icon. Activating it opens the search overlay and the keyboard immediately.
- Re-tapping Library returns to the Library root.
- RTL mirrors the order. Home stays at the start edge.
- Back is the system back stack. The bar does not exit the app on a first tap.

### Mini player

- Height 64dp. Padding horizontal `sm`, vertical 4dp. It sits directly above the navigation bar.
- Artwork 48dp, radius `sm`, the track’s own cover, then the album cover.
- Title `titleCompact`, subtitle `bodyCompact`, one line each, ellipsized. Empty subtitle when there is no artist.
- Play/pause and skip are 48dp targets. Visual glyphs may be 24dp.
- Elevation level 2. In Liquid Glass, this is one of the allowed blur surfaces.
- Swipe as in the micro-interaction table. A second control (the skip buttons) performs the same actions.

### List row

The row used by songs, albums, artists, folders, playlists, and the former tab screens.

- Minimum height 64dp. Padding vertical `sm`, horizontal `lg`.
- Artwork 48dp at the start, radius `sm`. When art exists, show it. When it does not, show a flat `elevated` tile with the Nava mark at 40% opacity. Do not use a generic note glyph in place of real art.
- Title and subtitle as above. Metadata goes through `isolate()`.
- Overflow is a 48dp icon button with a content description. Swipe actions may exist beside it; they are not the only way to like, queue, or hide.
- Lazy list, stable key = the entity id. No full-list recomposition on a press.

### Home

Denser than the 0.8 shelves. One top bar, not an expanding large bar. Shelf titles use `titleCompact`. A card does not repeat its shelf name.

- Continue listening is one full-width row (`rowMin` tall, art `rowArt`). It is shown only while playback is idle and the last-played song is still in the library. Art is the track cover, then the album cover. No generic note when an id exists.
- Pinned folders and Recently played are compact rows. Other shelves use the `card` size (112dp at comfortable density).
- Density scales those sizes on the 4dp grid. `rowMin` never goes below 48dp. Comfortable bases: art 48, row 64, recently-played width 200, pinned width 320, card 112, wash 160.

### Collapsing header

Used by album, artist, playlist, folder, and the same family of lists.

- Expanded height 168dp, collapsed into a 64dp top bar, driven by scroll.
- Artwork gradient (or the style’s header variant) fills the expanded area.
- Title uses `headline` when expanded and `title` when collapsed.
- Play and Shuffle sit in the expanded header: visual circles 40dp, touch targets 48dp, gap `md`. Play is a `primary` fill with `onPrimary`. Shuffle is an `elevated` fill with `textPrimary`. They are circles, not full-width bars.
- One header per screen. TalkBack order: title, play, shuffle, then the list. The artwork is decorative.

### Sort sheet

Replaces the transparent dropdown.

- Modal bottom sheet. Container is opaque `elevated` (alpha 1). Top radius `lg` (style may raise it). Scrim is `scrim`.
- Options, in order: Title, Artist, Album, Date added, Play count, Duration, Last played, File name, Folder. Each row is at least 48dp. The check sits at the end with `lg` of clear space so it never covers the label. Labels do not clip.
- Ascending / Descending is a two-segment control above the list, with those words visible, not an overlapping icon.
- The choice is persisted per list, and the sheet is available on every list and every playlist (user and automatic).
- Dismiss by scrim tap, swipe down, and a close control with a name.

### Search overlay

- An overlay on the current screen, not a separate browse page. No browse tiles. No picked-song history on this surface (Recently picked stays a Library row).
- The field takes focus immediately and shows the keyboard. IME Search or Enter commits the query, stores that submitted string in query history, and shows the results list. Per-keystroke history is not recorded.
- Suggestions under the field are submitted queries only, until the user commits.
- A live filter, if the implementation task adds one, waits 200ms, runs off the main thread, and does not write history.
- Results are a `CompactRow` list.

### Snackbar

- Shown above the mini player, inset by `lg`.
- A reversible action (including “Hidden from the library”) includes Undo.
- It dismisses after 4 seconds and when navigation changes destination. It does not remain on screen across a tab change.
- One snackbar at a time. The message is a polite live region.
- Fill `elevated`, text `textPrimary`, action label `primary`.

## Accessibility and RTL

- Targets 48dp, gaps at least 8dp, insets respected (status bar, navigation bar, display cutout).
- Contrast floors above. Focus is a 2dp `primary` outline, visible on a keyboard or directional-pad move.
- Every icon-only control has a content description in English and Persian. Decorative art and the launcher mark in a row placeholder are hidden from TalkBack.
- TalkBack order follows visual order after mirroring. Custom traversal only to match that order.
- `fontScale` is never disabled globally. Verify the shell at 1.3.
- Drag and swipe have a visible button that does the same thing (overflow, skip, sort, close).
- RTL: layout direction mirrors padding, alignment, the navigation order, the list row, the swipe axes, and the bento grid. The launcher mark does not mirror. Back, next, and previous icons do mirror. Persian alphabet scroller letters are the letters actually present in that list, including Persian letters, not a fixed Latin A–Z strip.
- Strings for every new label go in `values/strings.xml` and `values-fa/strings.xml` in the same implementation task. This document does not add string resources.

## Icon and logo

Original mark. No wordmark on the icon. No GramMusic name, logo, or borrowed mark. No eighth note, gramophone, paper plane, or circled soundwave that copies another player.

**Concept.** Three rounded vertical bars — a short pulse — with a thin arc above them. At launcher size it reads as a sound mark. It is not a Latin “N”, so the Persian UI does not depend on a Latin letter.

**Canvas.** Adaptive icon, 108×108 dp. The mark stays inside the 66dp-diameter safe circle centered at (54, 54). Foreground and background are separate vectors. A monochrome themed-icon layer (Android 13+) is the same silhouette in one color, with no gradient and no translucent bars.

**Geometry** (dp, origin top-left of the 108 canvas). Bars are capsules (corner radius half the width). They share a baseline.

| Part | x | top | size | Fill |
|---|---|---|---|---|
| Left bar | 36 | 50 | 8 × 26 | Accent `#38BDF8` |
| Center bar | 50 | 36 | 8 × 40 | Primary `#20C978` |
| Right bar | 64 | 56 | 8 × 20 | Secondary `#8B5CF6` |
| Halo | arc | — | radius 18, stroke 2 | Accent `#38BDF8` at 70% |

The halo is centered at (54, 52) and sweeps from 210° to 330° (the upper arc). Its crest sits 2dp above the center bar. Round caps. If a mask clips the stroke, shorten the sweep before shrinking the bars.

**Background layer.** Solid `#101114`. No gradient (masks clip gradients into uneven bands). The OLED user setting does not change the installed launcher asset; the in-app mark follows tokens instead.

**In-app logo.** The same geometry in a 24dp viewport, colored from `primary`, `secondary`, and `accent`, so a style switch recolors it. Splash is `background` with the mark centered. The only splash motion is a `short` opacity fade, and it is skipped when motion is reduced. The word “Nava” or “نوا” is type under the mark on the splash and in About, not part of the icon.

**Monochrome.** One filled silhouette of the three bars plus the halo. The system tints it.

## What later tasks change in code

`docs/ui/design-system.md` and the current `NavaMotion` defaults (press 200, medium 300, long 500) stay until the token task replaces them with this spec. New screens written for 0.9.0 follow this document. Shipped screens are migrated by their own tasks, which delete the duplicate UI they replace.

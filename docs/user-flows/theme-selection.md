# UF-11 Theme selection

Phase: MVP is mode, Material You, and three presets. Accent picker, artwork colors, style options, and import/export are Phase 4. Tokens are in `docs/ui/design-system.md`.

## Flowchart

```mermaid
flowchart TD
  Open[S19 Theme]
  Mode[System Light Dark AMOLED]
  Dynamic{API 31+ and switch on?}
  Preset[Ink Ocean Firuze]
  Apply[NavaTheme recomposes]
  Open --> Mode --> Dynamic
  Dynamic -->|yes| Apply
  Dynamic -->|no| Preset --> Apply
```

## Steps

| Step | Detail | Phase |
|---|---|---|
| 1 | Settings, Theme, opens S19 | MVP |
| 2 | Mode is a segmented control: System, Light, Dark, AMOLED. AMOLED forces dark surfaces to pure black and ignores the system light theme | MVP |
| 3 | "Use device colors" is visible on API 31+. On it, the preset is stored but not applied, and Material You provides the scheme. Off it, the preset applies | MVP |
| 4 | Below API 31 the switch is hidden and presets always apply | MVP |
| 5 | Tapping a preset writes `ThemeSettings` and the UI updates immediately. No restart | MVP |
| 6 | A preview on the Theme screen shows a sample row and a mini player in the current colors, corner radius, and glass border | shipped in p40 |
| 7 | Accent swatches announce the color name and number. Nava green stays `#1DB954` | shipped in p40 |
| 8 | Colors from artwork, artwork blur, corner radius (Compact 0.5, Default 1.0, Rounded 1.5), and glass intensity (default 0.6) persist in DataStore and apply immediately, including widget colors and corner radius | shipped in p40 |
| 9 | Export and import a theme JSON file | Phase 4 |

The picker shows Nava, Ink, Ocean, Forest, Sunset, Rose, and Lavender. Nava is the default. Unknown preset ids resolve to Nava.

## Edge cases

- System theme changes while mode is System: follow it without losing the preset.
- AMOLED plus Material You: dynamic colors apply, and the surface roles listed in the design system are forced to black. Primary may stay dynamic.
- Contrast: if a dynamic scheme fails the AA pairs we check in tests, fall back to the selected preset for those roles only. The design-system doc names the pairs.
- Theme applies to Compose screens. The media notification uses the system media style in MVP, not a custom palette.
- Demo and signed-in sessions share the theme. It is device-global.
- RTL does not mirror the color preview.

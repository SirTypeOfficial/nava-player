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
| 6 | A preview strip on S19 shows a fake `TrackRow` and a mini player in the pending colors | MVP |
| 7 | Accent picker and hex field | Phase 4 |
| 8 | "Colors from the album art" on Now Playing | Phase 4 |
| 9 | Export and import a theme JSON file | Phase 4 |

Presets shipped in the picker for MVP: Ink, Ocean, Firuze. The others exist in data and stay out of the picker.

## Edge cases

- System theme changes while mode is System: follow it without losing the preset.
- AMOLED plus Material You: dynamic colors apply, and the surface roles listed in the design system are forced to black. Primary may stay dynamic.
- Contrast: if a dynamic scheme fails the AA pairs we check in tests, fall back to the selected preset for those roles only. The design-system doc names the pairs.
- Theme applies to Compose screens. The media notification uses the system media style in MVP, not a custom palette.
- Demo and signed-in sessions share the theme. It is device-global.
- RTL does not mirror the color preview.

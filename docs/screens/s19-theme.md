# S19 Theme

- Phase: MVP
- Route: `Theme`
- Spec: UF-11

## Purpose

Pick appearance mode, Material You, and a preset.

## Entry points

Settings.

## Layout

```text
+----------------------------------+
| <  Theme                         |
| [System|Light|Dark|AMOLED]       |
| Use device colors        [sw]    |
| (Ink) (Ocean) (Firuze)           |
|                                  |
| preview TrackRow                 |
| preview mini player              |
+----------------------------------+
```

## Components

Segmented buttons, switch, preset circles, preview using real `TrackRow` and `MiniPlayer` in a non-interactive box.

## States

Content. The switch is gone below API 31, and that is not an empty state.

## Actions

Every control writes `SettingsStore` immediately.

## Navigation

Back.

## RTL

Segmented button order follows layout direction. Preview does not mirror artwork.

## Accessibility

The segmented control exposes the selected mode. Preset circles include the preset name, not just a color.

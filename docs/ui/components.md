# Component catalog

Package `io.github.sirtypeofficial.nava.designsystem.component`. Each component is stateless. The caller passes values and lambdas. Previews exist for light, dark, and RTL.

## MiniPlayer

| Prop | Type | Notes |
|---|---|---|
| title | String | one line, ellipsis |
| artist | String | one line |
| artwork | ImageRequest or null | |
| playing | Boolean | |
| onToggle | () -> Unit | |
| onNext | () -> Unit | |
| onBody | () -> Unit | opens Now Playing |

States: playing, paused, buffering (toggle slot shows a 24 dp progress circle and ignores `onToggle`). Hidden by the shell when the queue is empty, not by an internal flag.

## TrackRow

| Prop | Type |
|---|---|
| title | String |
| artist | String |
| durationLabel | String |
| artwork | model? |
| source | SourceKind |
| clusterCount | Int |
| favorite | Boolean |
| trackNumber | Int? |
| onClick | () -> Unit |
| onOverflow | () -> Unit |

States: default, pressed, selected (multi-select is Phase 2, leave the parameter off until then). `clusterCount > 1` shows badge `×{count}`. Duration is `m:ss` under one hour and `h:mm:ss` at or above one hour.

## AlbumCard

| Prop | Type |
|---|---|
| title | String |
| artist | String? |
| artwork | model? |
| onClick | () -> Unit |

Placeholder when artwork is null: container color and a note icon with `contentDescription = null`.

## SourceBadge

| Prop | Type |
|---|---|
| source | SourceKind |

Telegram uses `sourceTelegram`. MediaStore and Saf both use `sourceLocal` and the labels "Telegram" and "Phone" from strings. The badge is text plus color, never color alone.

## SeekBar

| Prop | Type |
|---|---|
| positionMs | Long |
| durationMs | Long |
| onSeek | (Long) -> Unit |

Dragging updates a local position. `onSeek` fires on release. When `durationMs` is 0, the bar is disabled.

## LyricsView

Phase 3. Props: `lines`, `activeIndex`, `rtl`, `onLineClick`. Active line uses `titleMedium`. Others use `body` and `onSurfaceVariant`.

## EmptyState

| Prop | Type |
|---|---|
| title | String |
| body | String |
| actionLabel | String? |
| onAction | (() -> Unit)? |

Used for every UF-14 empty case.

## ErrorState

| Prop | Type |
|---|---|
| title | String |
| body | String |
| onRetry | () -> Unit |

## NavaButton

Primary and text variants. Full width when the screen spec stacks buttons. Minimum height 48 dp.

## FilterChip

Selected and unselected. Used for source and chats.

## SettingsRow

Title, optional subtitle, trailing slot (switch, chevron, or value text). The whole row is the click target when it navigates. A switch row toggles from the row and the switch.

## SectionHeader

`label` style, `onSurfaceVariant`.

## HintBanner

Title, body, two actions. Used for the duplicate hint. Not modal.

## States that are not separate components

Loading: Material circular progress, 48 dp, centered, `contentDescription` "Loading".
Pull to refresh: Material pull-to-refresh.

## Content color

Icons use `onSurfaceVariant` unless they are on a primary button. Disabled content is 38% opacity of the enabled color and is removed from the click action. Disabled controls stay in the accessibility tree with the disabled state.

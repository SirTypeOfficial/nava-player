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

The bar is a floating glass pill (`NavaShapes.pill`) just above the navigation pill. Its surface is the theme surface mixed toward the artwork accent (`miniPlayerFill`, capped by `tintKeepingContrast`). At the default glass intensity the fill is about 70% alpha with a 1 dp hairline, animated over `NavaMotion.emphasizedMs`. On API 31 the glass fill is also blurred. Below API 31 the same scrim is used and the blur is omitted (`glassLayers`). A 2 dp progress line uses the accent only when that color meets 3:1 on the tinted surface. Play/pause and next are visible; previous is a swipe toward the layout start and an accessibility action. A swipe toward the layout end skips next. The pill springs back. The artwork is a shared element (`SharedTransitionLayout`, Compose 1.12) into Now Playing. Artwork corners use `NavaShapes.medium`.

Now Playing is a full-screen sheet, not a route. The drag handle, artwork swipe, transport row, and the Lyrics, audio output, and queue buttons are at least 48 dp. The artwork corner is `NavaShapes.large`. System back closes the sheet.

The navigation pill uses the same glass tokens: Home, Library, and Folders, with the selected item in the accent tint, and a separate round Search button. Settings is a gear on Home and Library.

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

A song row can take a swipe target. Swipe toward the layout end and toward the layout start run the actions saved in Settings (defaults: Like, and Add to queue). The reveal is coloured, the icon is labelled, and the threshold ticks a haptic. Like uses the accent and plays a heart inside the row, then the row springs back. Reduce motion skips the heart and still toggles the like. The reveal is clipped to the row. Reorder mode and the queue do not use this swipe. The same actions are custom accessibility actions. The whole row stays a button.

## AlbumCard

| Prop | Type |
|---|---|
| title | String |
| artist | String? |
| artwork | model? |
| onClick | () -> Unit |

Placeholder when artwork is null: container color and a note icon with `contentDescription = null`.

`AlbumArt` / `TrackRow` load a thumbnail through Coil: embedded picture for a MediaStore id, then `content://media/external/audio/albumart/{id}`, then the note placeholder. The request is 192 px on a background dispatcher, with a memory-cache key of media id plus album id. Song lists pass both ids. A row that omits them stays on the placeholder.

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

## SettingsCategoryRow

Music folders and other nested entries. Leading icon in a 40 dp rounded square (`primaryContainer` / `onPrimaryContainer`), bold title, one-line summary, trailing auto-mirrored chevron. Minimum height 72 dp. Horizontal padding 16 dp. The row is the button. A divider sits under every row except the last, inset to the title.

The settings root uses `SettingsSectionCard` instead: a rounded card, a coloured icon heading, the same title and summary, and a chevron. Minimum height 72 dp. The card is the button. A search field sits above the cards.

## SettingSwitch

Title, supporting text, trailing pill switch. Checked track is `colorScheme.primary` and the checked thumb is `onPrimary`. Minimum height 48 dp. The row is one switch: a tap on the title toggles it. A disabled row does not. A choice with a few options uses a segmented row instead of a dialog. Each label stays on one line, including “Add to queue” and the Persian labels. The row scrolls sideways when the labels are wider than the phone. Touch targets stay at least 48 dp. TalkBack reads the row title and the option, and each option is a radio button.

## SectionHeader

`labelLarge`, bold, `primary`. Horizontal padding 16 dp, vertical padding 8 dp.

## FolderRow

Music folders. Bold folder name, one-line parent path, song count. `storage/emulated/0` is shown as Internal storage. The parent keeps at most three named segments; a longer path keeps the first, an ellipsis, and the last two. The trailing chip cycles Default, Included, Excluded and exposes the folder name plus the state. Excluded rows dim the title and path. Search and the All / Included / Excluded chips stay above the list. The chips show counts.

## HintBanner

Title, body, two actions. Used for the duplicate hint. Not modal.

## Skeleton

`Skeleton` is a rounded placeholder. `SkeletonLines` and `HomeSkeleton` group them and expose one "Loading" description. When `skeletonShimmers` is false (animator scale is 0), the color stays `surfaceContainerHigh` and does not pulse.

## AccentHeader and RoundPlayShuffle

`AdaptiveHeader` paints a vertical gradient from the cover colour down to `background`, with a blurred cover and a scrim behind it. No cover, or Colors from artwork off, leaves a flat theme surface. `headerContrast` chooses the title colour and darkens the top until that colour meets WCAG AA on the top and on the surface. Below API 31 the blur is a scrim only. `DetailTopBar` keeps the back button pinned; the large title scrolls with the list and returns to the bar after the header leaves. `RoundPlayShuffle` is a 56 dp primary circle and a shuffle circle, both at least 48 dp. Play does not mirror. Back uses `AutoMirrored`.

## Jump-back tile and search browse

Jump back in uses equal-width pairs (`weight(1f)` inside a full-width `Row`), 56 dp art flush to the start, a bold two-line title, 6 dp corners, and `surfaceContainerHigh`. An odd last item spans the row.

Search browse tiles are 96 dp, two columns, 8 dp gaps, rounded with `NavaRadius.small`. Fill colors come from `ThemeAccentSwatches`. The label is black or white from `labelIsBlack`.

## Sort sheet

`SortSheet` is an opaque bottom sheet (`ModalBottomSheet`, or a dialog with the same body when Reduce motion is on). The container uses the elevated token at full opacity, the top corners use the large shape, and a scrim covers the list underneath. The button is the existing Sort action. Rows are Title, Artist, Album, Date added, Play count, Duration, Last played, File name, and Folder. Each row is at least 48 dp, the label is not clipped, and the check sits at the end with large spacing. The selected row sets `selected` and a state description (Selected / Not selected). Ascending and Descending are words in a segmented control. Choosing a field closes the sheet. Choosing a direction leaves it open. Scrim, swipe, and Close dismiss it. Each list stores its own choice.

## Track context sheet

Long-press or the song overflow opens one `ModalBottomSheet` (a plain bottom panel when Reduce motion is on). The header shows artwork, title, and artist over a blurred cover. Below API 31 the blur is omitted and the scrim stays. Rows are Play next, Add to queue, Add to playlist, Favorite, Go to album, Go to artist, Go to folder, Hide from library, Share, and File info. Go to folder is omitted when the song has no folder and no Telegram chat. Share is omitted for a Telegram-only row. The queue adds Remove, Move up, and Move down. Every row is at least 48 dp and labelled.

## States that are not separate components

Loading: Material circular progress, 48 dp, centered, `contentDescription` "Loading".
Pull to refresh: Material pull-to-refresh.

## Content color

Icons use `onSurfaceVariant` unless they are on a primary button. Disabled content is 38% opacity of the enabled color and is removed from the click action. Disabled controls stay in the accessibility tree with the disabled state.

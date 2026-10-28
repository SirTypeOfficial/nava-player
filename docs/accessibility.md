# Accessibility

Code review for TalkBack labels, roles, and control state. A pass on a device is still required before 1.0.

## Checked in code

- Icon buttons for back, close, play, pause, previous, next, shuffle, repeat, favorite, sort, search clear, song menu, playlist menu, queue reorder, and sleep timer close have a content description.
- The home-screen widget artwork and transport actions have descriptions.
- `contentDescription = null` stays only where a sibling label covers the same control, or the icon is decorative inside a labeled control: bottom-bar icons (the tab label is the name), sleep-timer and queue icons inside their text buttons, favorite icons inside menu items that already name the action, status-message icons beside a title, and album art in a row that already shows the title. Now Playing and the mini player pass an artwork description through, including the placeholder.
- Custom clickable rows set `Role.Button`: song rows, album grids, artist album chips, Home cards, queue rows, the mini player, and Settings rows that are not already a button or radio (Telegram, About links, privacy, confirmations, choices).
- Next-up rows and choice-dialog rows keep the child `RadioButton`, which already exposes the radio role and the selected state. Accent swatches use `Role.RadioButton`.
- Switches (settings, Telegram sources, sleep fade) set a content description and an on/off state description. Sliders (seek, speed, pitch, crossfade, ReplayGain, equalizer) set a content description and a state description. Shuffle sets an on/off state description. Play/pause already sets a state description.

## Device TalkBack

- [ ] Bottom bar: Home, Library, Search, Settings, in English and Persian.
- [ ] Home cards and empty actions. Library songs, albums, and artists, including paging retry.
- [ ] Album, artist, and playlist screens, including play and overflow menus.
- [ ] Mini player: open, play/pause, and the previous/next actions. Now Playing: seek, times, transport, shuffle, repeat, favorite, sleep timer, queue.
- [ ] Settings: switches announce on/off, sliders announce the value, accent swatches announce the number, About opens the privacy text and the policy link.
- [ ] Telegram sign-in controls and source switches.
- [ ] Home-screen widget controls.
- [ ] Font scale around 1.3 and 2.0, and Persian right-to-left, without clipped labels.

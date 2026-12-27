# feat_21: Custom party skins

## Description

Add a skin system and four selectable looks: three party/game concepts plus the
classic dark look as a fallback. The default skin is **Neon Party**, and the
selected skin is persisted in DataStore.

### Skins
- **Neon Party** (default) — midnight purple background, hot pink/cyan/gold
  accents, confetti and diagonal club beams, neon microphone artwork.
- **Arcade** — dark navy, coin-op yellow/red/mint accents, synthwave floor
  grid, pixel stars and scanlines, joystick artwork.
- **Disco Glam** — plum/black with gold/magenta/violet accents, spotlight rays
  and diamond sparkles, mirror-ball artwork.
- **Classic** — clean dark karaoke look kept as a fallback.

### Applied across the app
- Settings gets an **App Skin** picker with live previews and persists the
  selection immediately via DataStore.
- Settings, library/start/error/loading screens and cards follow the active
  skin palette and backdrop.
- In-player HUD uses a skin panel with status chips for Pitch, Vocal, Lyrics
  and Queue; bottom remote hints are chip-style.
- Search & queue panel, search field, result cards and queue rows are skinned
  with focus rings and status badges.
- Filler screen gets a top-left filler-mode HUD badge and a party-styled
  intermission prompt with artwork and skin-colored actions.
- Native lyrics colors, AI-generated notice, countdown ring/number and sparkle
  transition colors follow the active skin.
- Custom vector artwork is bundled per skin, plus lightweight Canvas backdrops
  and decorative effects (no heavy animations behind video).

## Acceptance criteria

- [x] Neon Party is the default skin; Classic remains available as fallback
- [x] Arcade and Disco Glam are available alongside Neon Party and Classic
- [x] Skin choice is shown in Settings with preview cards and persists
- [x] Changing the skin updates the whole app immediately
- [x] All in-game overlays (player HUD, filler prompt, search/queue panel,
      countdown, sparkles, native lyrics) use the active skin
- [x] Library, start/setup/loading/error screens and Settings use the active skin
- [x] Playback behavior, remote controls and transition/countdown settings are
      unchanged

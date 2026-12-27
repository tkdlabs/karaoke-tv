# feat_16: Filler-first start screen

## Description

Turn the app's starting screen into a party-friendly idle screen. When the
backend is reachable and a filler song is configured, the app starts on the
filler player with a prompt to pick the next song. Setup, loading, connection
errors, and configurations without a filler song fall back to the existing
library/state screens instead of starting playback.

The filler start screen must still provide access to the song library and
settings so neither is hidden behind the filler playback.

## Behavior

- Start destination checks backend setup/loading/error state before attempting
  filler playback.
- With a configured filler song and at least one playable song, start on the
  filler player with a "Pick your next song" prompt.
- The prompt offers **Search for a song**, **Browse library**, and **Settings**
  actions, usable with the TV remote D-pad/OK.
- Selecting a song from the start screen's picker starts that song immediately
  in the player.
- Back or **Browse library** opens the song library.
- Connection errors show the configured URL, a **Retry** action that reloads
  songs, and access to Settings.
- No backend URL shows the first-run setup screen; no configured filler song
  or no playable songs falls back to the library screen.

## Acceptance criteria

- [x] Start screen shows filler playback when filler is configured and ready
- [x] Prompt includes working Search, Browse library, and Settings actions
- [x] D-pad focus works across the prompt buttons and picker
- [x] Picking a song transitions from the start screen into the player
- [x] Back/Browse library opens the library
- [x] Error state supports Retry and Settings
- [x] Setup/loading/empty/filler-off states remain usable via library fallback
- [x] Queue-empty filler, player controls, and generated intro overlay still work

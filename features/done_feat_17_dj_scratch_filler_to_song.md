# feat_17: DJ scratch transition from filler into a song

## Description

Let the filler screen hand off into full singing with a short DJ-style vinyl
record scratch: the currently playing filler clip slows down like a turntable
spinning down while a synthesized scratch SFX plays, then the selected song
starts from the beginning in the player.

The currently playing filler song must be pickable directly from the filler
prompt and from the song picker so users can choose the song they are already
hearing as the one to sing next.

## Behavior

- Filler prompt includes a **Sing this song** action for the current filler
  track alongside **Search for a song** (and the start-screen library/settings
  actions).
- The filler search picker allows selecting the currently playing filler song.
- Picking any song from the filler screen starts a ~900 ms transition:
  - Plays a synthesized DJ vinyl scratch/spin-down SFX (no external asset).
  - Slows filler audio speed and pitch together and slows the filler video.
  - Fades the filler audio out and pauses playback.
  - Then opens the selected song in the player at its beginning.
- Picking the current filler song uses the same transition and restarts that
  song from 0:00 for singing.
- Remote input is ignored during the scratch transition to prevent double
  picks.

## Acceptance criteria

- [x] Current filler song can be picked directly from the filler prompt
- [x] Current filler song is selectable in the filler picker
- [x] Picking from filler plays a DJ-style vinyl scratch SFX and visibly/audibly
      slows the filler audio/video before handing off
- [x] Selected song always starts from the beginning in the normal player
- [x] Works from both filler-first start screen and queue-empty filler mode
- [x] Input is blocked during the transition and normal filler/search behavior
      otherwise remains intact
- [x] SFX errors are non-fatal and logged

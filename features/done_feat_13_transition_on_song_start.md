# feat_13: Transition effect when karaoke starts

## Description

Play the sparkle/fade transition before the first song starts too, not only on
queue and filler boundaries.

- Selecting a song from the library triggers the transition overlay immediately.
- The dark fade and sparkle effect holds while the player loads the song, then
  fades out once the song is ready to play.
- Picking a new song from filler mode triggers the same start transition.
- Respects the hidden transition config (`sparks`, `crossfade`, `duration_ms`,
  `sparkle_variant`).
- Leaving the player while a transition is waiting releases the fade.

## Acceptance criteria

- [x] Starting a song from the library plays the sparkle/fade transition first
- [x] Overlay waits for the song to be ready, then fades into playback
- [x] Picking a song from filler mode also transitions smoothly
- [x] Backing out during a pending transition does not leave the overlay stuck

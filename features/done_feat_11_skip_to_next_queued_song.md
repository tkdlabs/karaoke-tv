# feat_11: Skip to the next queued song while singing

## Description

Allow skipping the currently playing song and immediately advancing to the next
song in the queue without waiting for the current song to end.

- While a song is playing and the queue has upcoming songs:
  - `KEYCODE_MEDIA_NEXT`, gamepad right shoulder (`KEYCODE_BUTTON_R1`), or the
    keyboard `N` key skips to the next queued song.
  - The search & queue panel shows a **Skip** button in the queue header.
  - The player HUD hint advertises `N Skip` when a song is queued.
- Skipping uses the same queue-transition path as natural song end, including
  the sparks/fade transition and retaining the session vocal level while
  resetting pitch for the next song.
- When the queue is empty, skip is a no-op.

## Acceptance criteria

- [x] Media next / N skips the current song to the next queued song
- [x] Queue panel has a Skip button enabled when songs are queued
- [x] Skip triggers the queue transition effect
- [x] Vocal mode survives the skip; pitch resets for the new song
- [x] Queue-empty skip does nothing

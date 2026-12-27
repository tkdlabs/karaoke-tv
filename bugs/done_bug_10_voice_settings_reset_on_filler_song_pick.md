# bug_10: Voice settings reset when picking a song after the queue ends

## Symptom

After the queue finishes and filler mode starts, picking the currently playing
filler song to sing resets voice settings from the previous queue (pitch and
vocal level should carry over).

## Root cause

- Pitch was remembered locally inside `PlayerScreen`, which is keyed by song id
  and disposed when playback moves to filler mode, so picking a song from
  filler always restarted at pitch 0.
- Vocal index was already hoisted in `MainActivity` and kept across this path,
  but pitch was not part of the shared session state.

## Fix

- Hoist pitch state to `MainActivity` alongside `vocalIndex`.
- Retain both pitch and vocal level when picking a song from filler mode after
  the queue ends.
- Reset pitch to 0 for fresh library selections and queued-next transitions,
  while retaining vocal level as established in bug_08.

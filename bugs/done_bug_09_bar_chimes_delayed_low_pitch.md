# bug_09: Bar chimes lag behind sparkles and sound too low

## Symptom
The synthesized bar chimes started well after the sparkle transition began, and
the notes sounded low and dull instead of bright/sparkly.

## Root cause
- The entire 3-second stereo PCM clip was synthesized synchronously on every
  transition inside the playback thread. On the TV this took long enough that
  `AudioTrack.play()` happened ~1.5s after the visual transition started.
- The per-sample inner loop called `sin()` and `exp()` for every partial, which
  was expensive, and the note range was only C6–D7.

## Fix
- Prewarm a small set of pre-rendered static AudioTrack instances at app
  startup so playback starts immediately with the sparkles.
- Use recursive oscillators and decay multipliers instead of per-sample
  `sin`/`exp`.
- Raise the chime range to a high C7–E8 pentatonic sparkle and tighten decays for
  a brighter, tinkly tone.

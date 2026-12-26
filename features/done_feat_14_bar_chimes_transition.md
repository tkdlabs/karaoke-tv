# feat_14: Synthesized bar chimes with sparkle transitions

## Description

Play a soft bar-chime cascade alongside the sparkle transition effects.

- Sound is synthesized on-device with `AudioTrack` (no bundled sample, no
  third-party licensing concerns, no APK size increase).
- A cascade of 8 high metallic chime strikes with inharmonic bar partials and
  random stereo panning plays for every sparkle transition: song start, queued
  song changes, and filler clip boundaries.
- The chime runs on a background thread and stops/releases any previous chime
  before playing a new one.
- Respects the hidden transition config: new `chimes` boolean (default enabled),
  and only plays when sparkles are also enabled.

## Hidden config

```bash
adb shell am broadcast \
  -a com.tkdlabs.karaoke.action.SET_TRANSITION_CONFIG \
  -n com.tkdlabs.karaoke/.HiddenConfigReceiver \
  --ez chimes true
```

## Acceptance criteria

- [x] Bar-chime sound synthesized with metallic partials and decay
- [x] Plays with sparkle transitions including first song and filler clips
- [x] Can be disabled through hidden config without changing sparkles
- [x] No external audio asset or license dependency
- [x] Playback errors are non-fatal and logged

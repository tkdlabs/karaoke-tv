# feat_10: Playback transition effects

## Description

Add a sparks particle + fade/crossfade transition effect at playback boundaries:

- Between queued songs: when the current song ends and the next queued song
  starts, the screen fades to dark with a sparks burst, waits for the next song
  to be ready, then fades into playback.
- Between filler segments: each 30-second filler clip boundary triggers the same
  sparks/fade effect while the audio crossfades and the video switches.
- Both effects are configurable through a hidden config (not shown in Settings):
  - `sparks` — particle burst on/off
  - `crossfade` — dark fade in/out (and filler audio crossfade) on/off
  - `duration_ms` — visual transition duration (400–3000 ms, default 1100)

## Hidden configuration

Stored in DataStore under `hidden_transition_*` keys with no Settings UI. Can be
changed on-device with a broadcast:

```bash
adb shell am broadcast \
  -a com.tkdlabs.karaoke.action.SET_TRANSITION_CONFIG \
  -n com.tkdlabs.karaoke/.HiddenConfigReceiver \
  --ez sparks true \
  --ez crossfade true \
  --ei duration_ms 1100
```

Any subset of extras may be sent; omitted values keep their current setting.

## Acceptance criteria

- [x] Sparks particle burst renders during transition effects
- [x] Crossfade/fade overlay masks queued song changes and waits for the next
      song to become ready
- [x] Filler segment transitions show sparks/fade and keep audio crossfade
- [x] Hidden config can disable sparks and/or crossfade independently
- [x] Hidden config is not exposed in the Settings screen

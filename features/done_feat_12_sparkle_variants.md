# feat_12: Alternating sparkle variants

## Description

Make the playback transition sparkles alternate between several visual styles
instead of using only a radial burst. The primary yellow-gold glitter wave is
inspired by golden glitter dust with four-point star glints.

Variants alternate on each transition by default:

1. **Golden wave** — flowing golden glitter ribbon with dense micro-dust and
   twinkling four-point stars sweeping across the screen.
2. **Star twinkle** — scattered stars and warm glitter drifting and twinkling
   across the screen.
3. **Radial burst** — the original centered spark burst, enhanced with star
   glints.

Both queued-song transitions and filler-clip transitions use the alternating
styles.

## Hidden config

The hidden transition config gains `sparkle_variant`:

- `alternate` (default) — cycle through all variants
- `wave`, `stars`, `burst` — force a single style

```bash
adb shell am broadcast \
  -a com.tkdlabs.karaoke.action.SET_TRANSITION_CONFIG \
  -n com.tkdlabs.karaoke/.HiddenConfigReceiver \
  --es sparkle_variant wave
```

## Acceptance criteria

- [x] Golden glitter wave variant with dust trail and four-point stars
- [x] Star twinkle variant with drifting glints
- [x] Radial burst variant enhanced with stars
- [x] Variants alternate automatically per transition
- [x] Hidden config can force a specific variant
- [x] Works for queued song changes and filler segment transitions

# feat_20: Longer vinyl scratch transition SFX

## Description

Extend the filler-to-song vinyl scratch transition so the synthesized scratch
SFX and the synchronized filler audio/video pitch bend run for about 4 seconds
instead of 1 second.

- `VinylScratch.DURATION_MS` increases from 1s to 4s.
- Scratch strokes stretch proportionally across the full clip so there is no
  silent tail after the initial strokes.
- The filler playback slowdown steps use finer ~50 ms increments so the longer
  pitch/speed bend stays smooth.

## Acceptance criteria

- [x] Vinyl scratch SFX lasts about 4 seconds
- [x] Scratch strokes span the whole 4-second clip
- [x] Filler audio/video slowdown stays in sync with the longer SFX and steps
      smoothly
- [x] Selected song still starts from the beginning afterward

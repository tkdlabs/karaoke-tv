# feat_18: Scratch SFX winds up before slowing down

## Description

Tweak the filler-to-song DJ scratch transition so the pitch first accelerates
briefly (turntable wind-up), then drops and slows down into the handoff.
Apply the same curve to both the synthesized vinyl SFX and the slowed filler
audio/video playback.

## Acceptance criteria

- [x] With the longer 1-second transition, filler audio/video speed and pitch
      ramp up briefly before ramping down to a spin-down
- [x] Synthesized scratch tone/cutoff sweeps upward first, then downward
- [x] Filler audio stays at full volume during the brief wind-up, then fades
      out during the slowdown
- [x] Selected song still starts from the beginning afterward

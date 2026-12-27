# feat_23: Mild live animations on home/loading and filler prompt

## Description

Add subtle living motion to make non-video screens and the filler prompt feel
more dynamic without distracting from playback.

- Animated skin backdrop (enabled on home/library/loading/settings, kept static
  behind video routes to save TV resources):
  - Neon Party: pulsing corner glows, swaying beam opacity, twinkling/swaying
    confetti.
  - Arcade: pulsing horizon/grid, twinkling pixel stars, drifting scanlines.
  - Disco Glam: gently swaying spotlight rays, twinkling mirror-ball
    sparkles, pulsing glow.
  - Classic: slow subtle background glow pulse.
- Library header, setup and loading artwork breathe gently via scale/alpha
  pulse; loading screen replaces static notes with an animated skin equalizer.
- Filler prompt gets a slowly cycling gradient border and animated equalizer
  bars beside “Pick your next song”; the top-left now-playing badge also has
  a subtle pulsing border.
- Border pulse animation runs in the draw phase so the filler screen is not
  recomposed every frame.

## Acceptance criteria

- [x] Home/library/loading screens show mild animated backdrop effects
- [x] Loading artwork pulses and loading equalizer animates
- [x] Filler prompt has pulsing color border and live equalizer bars
- [x] Filler now-playing badge pulses subtly
- [x] Backdrop animation is disabled on video routes to protect playback
      performance
- [x] Builds and runs on the TV

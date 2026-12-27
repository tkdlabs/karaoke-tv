# feat_24: Show skin backdrop behind video surfaces

## Description

Keep the active skin backdrop visible behind the video surface in player and
filler modes so that blank/loading video frames show the party background
instead of plain black.

- Replace the opaque SurfaceView PlayerView with an XML-inflated PlayerView
  using `surface_type="texture_view"`, transparent shutter/background and no
  controller.
- Keep the animated skin backdrop visible behind video when no video frame is
  being rendered; switch it to a static frame while video is actually
  rendering to protect TV playback performance.
- Report video rendering state from player/filler ExoPlayer listeners up to
  MainActivity so the backdrop animation resumes when video becomes blank.

## Acceptance criteria

- [x] Player and filler video surfaces let the skin backdrop show through when
      video is blank/loading
- [x] Backdrop is the same active skin backdrop as home/library
- [x] Backdrop animates while video is blank and becomes static while video is
      rendering
- [x] Player/filler playback, video preloading and controls remain unchanged

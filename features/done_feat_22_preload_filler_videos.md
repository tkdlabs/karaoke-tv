# feat_22: Preload next filler video before segment transition

## Description

Filler mode currently prepares the next segment's video only after the
30-second boundary, causing a buffering gap during the sparkle transition.
Preload the next filler video ahead of the transition using a second video
player, then switch to it immediately at the boundary.

- Keep two muted video ExoPlayers (active + idle), mirroring the existing
  dual-audio setup.
- Start preparing/seeking the next song's video several seconds before the
  current filler fragment ends (6s lead, because TV decoder/prepare takes
  ~3.5-5s).
- At the boundary, switch the active video to the preloaded player immediately
  alongside the audio crossfade and sparkle, so the transition stays smooth.
- Same-song next fragments continue seeking the already-loaded video player.
- Clean up both video players when leaving filler mode.

## Acceptance criteria

- [x] Next filler video begins preloading ahead of the segment boundary
      (~6s lead) so it is ready before the transition
- [x] Video switch at filler boundaries does not wait for a fresh network load
      when preloading completes in time
- [x] Audio crossfade, sparkle transition, scratch handoff and filler prompt
      behavior remain unchanged
- [x] Both video players and the old active video are released/paused properly
      when switching or leaving filler mode

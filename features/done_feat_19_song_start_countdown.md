# feat_19: Song start countdown

## Description

Show a 3-2-1 countdown after the sparkle transition and before playback starts
for a new song, including queued-next and filler-to-song handoffs. Make the
countdown length configurable in Settings (3, 5, or 10 seconds).

- The countdown begins once the sparkle transition animation finishes.
- Playback (audio + video) is held until the countdown completes.
- Numbers count down one per second from the configured duration to 1.
- The countdown is drawn over a dark backdrop so it is readable on the TV.
- Filler clip transitions do not show a countdown.
- Leaving the player during a countdown cancels it cleanly.
- Settings shows a "Start Countdown" option with 3s / 5s / 10s choices
  (default 3s) persisted in DataStore.

## Acceptance criteria

- [x] Starting a song shows the sparkle transition, then a 3-2-1 style
      countdown, then begins playback
- [x] Moving to the next queued song (song end or skip) shows the same
      sparkle + countdown before playback
- [x] Picking a song from filler mode shows the countdown before playback
- [x] Settings offers 3s, 5s, and 10s countdown durations and persists the
      selection
- [x] Countdown duration changes the number of seconds shown
- [x] Filler clip boundaries do not show a countdown
- [x] Backing out during a countdown leaves no overlay or pending playback

# feat_07: Filler song when the queue is empty

## Description

When a song ends and the queue is empty, instead of immediately returning to the
library, play a configurable filler song as an intermission loop until the user
picks the next song.

- Settings gains a **Filler Song** picker with an **Off** option and every
  playable song in the library.
- When the queue empties after a song ends and a filler song is configured, the
  player switches to filler mode instead of navigating back to the library.
- Filler mode plays random ~30-second fragments of the filler song. Each new
  fragment is chosen randomly and is different from the previous one. Audio
  crossfades between fragments; the video seeks to the new fragment.
- A prominent overlay explains that the queue is empty and prompts the user to
  pick the next song.
- From the overlay, OK / Search / Blue opens the song search panel. Selecting a
  song starts it immediately as normal playback. Back returns to the library.

## Implementation notes

- Filler playback lives in `ui/FillerPlayerScreen.kt` with a muted video
  ExoPlayer and two audio ExoPlayers so the next fragment can be preloaded and
  crossfaded.
- Fragment timing uses a 30-second target; the next fragment start is picked
  from the valid range in the song and avoids repeating the previous start.
- Filler song selection is stored in DataStore as `filler_song_id`; an unset
  value disables filler mode and preserves the old return-to-library behavior.
- The filler uses the current session's vocal level at pitch 0.
- Reuses `PlayerSearchPanel` in "pick" mode (no queue section) and starts the
  selected song as soon as it is chosen.

## Acceptance criteria

- [x] Settings lets the user select a filler song or turn filler mode off
- [x] Song end with an empty queue starts the configured filler song
- [x] Filler plays random 30-second fragments, never the same fragment twice in
      a row, and crossfades audio between fragments
- [x] Filler overlay tells the user to pick the next song
- [x] Search from filler mode picks and starts a song immediately
- [x] Back from filler mode returns to the main library screen
- [x] Filler off preserves existing queue-empty behavior

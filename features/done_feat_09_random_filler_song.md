# feat_09: Random filler song option

## Description

Let filler mode alternate between songs instead of requiring a specific song to
be picked in Settings.

- The **Filler Song** picker gains a **Random** option alongside **Off** and the
  playable songs.
- When **Random** is selected, each 30-second filler clip picks a random
  playable song, avoiding the song that just played when other songs are
  available, and a random fragment within that song.
- Audio crossfades to the next clip and the video switches to the new song.
- **Off** keeps the existing behavior of returning to the library when the queue
  empties.

## Implementation notes

- Store the sentinel `Settings.RANDOM_FILLER_SONG_ID` in the existing
  `filler_song_id` DataStore preference.
- `FillerPlayerScreen` receives a `randomizeSongs` flag and picks a new random
  song for every fragment when enabled, excluding the current song when
  possible.
- The just-ended song is excluded from the first filler pick when alternatives
  exist.
- The active filler song is exposed in the overlay and search panel as clips
  rotate.

## Acceptance criteria

- [x] Settings shows Off, Random, and each playable song as filler options
- [x] Selecting Random alternates to a random playable song for each 30-second clip
- [x] Random avoids repeating the current song on consecutive clips when possible
- [x] Each clip gets a random fragment and crossfades between clips
- [x] A specific filler song still loops random fragments of that song only

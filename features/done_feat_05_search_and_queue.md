# feat_05: Song/artist search and playback queue

## Description

Add a karaoke-style search to the library screen and make search available
during playback without interrupting the current song.

- The library screen gets a search field that filters playable songs by title
  and artist as the user types.
- While a song is playing, the search opens as a side panel occupying at most
  one third of the screen width. Playback continues uninterrupted.
- Search results in the player panel can be added to an upcoming-song queue.
  The queue supports adding multiple songs, removing a single queued song, and
  clearing the whole queue.
- When the current song ends, the next queued song starts automatically. If the
  queue is empty, playback returns to the library.

## Controls

- Library: focus the search field and press OK to open the on-screen keyboard.
- Player: blue remote button, `Search` key, or `S` opens the search and queue
  panel; blue/Search or Back closes it. When the panel is open, Back closes the
  panel instead of leaving the player. Selecting a result queues it. Selecting a
  queued song removes it.
- Player with panel closed: existing pitch/vocal/lyrics controls are unchanged.

## Implementation notes

- Search is client-side over the already-loaded song library; matching is
  case-insensitive and supports multiple words across title and artist.
- The player panel is anchored to the right side, sized to 1/3 of screen width
  and full height, so it does not pause or replace the video/audio players.
- Queue state lives in `MainActivity` so it survives recomposition and drives
  automatic next-song playback.
- Selecting a song from the library starts a fresh session (clears any old
  queue). Leaving the player clears the current song and queue.
- Duplicate songs are not queued again, and the currently playing song cannot
  be queued.

## Acceptance criteria

- [x] Library has a search field filtering songs by title and artist
- [x] Empty search shows all playable songs; no matches shows a clear message
- [x] Player can open search while a song is playing without pausing playback
- [x] Player search panel takes at most 1/3 of screen width
- [x] Search results can be added to the queue while a song plays
- [x] Queue shows upcoming songs; songs can be removed individually or cleared
- [x] Next queued song starts automatically when the current song ends
- [x] Queue-empty song end and Back still return to the library
- [x] HUD controls hint mentions the search button

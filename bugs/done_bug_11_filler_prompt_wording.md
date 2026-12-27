# bug_11: Filler prompt wording is cluttered

## Symptom

The filler screen labels the mode and filler status too explicitly
("FILLER MODE", "PARTY READY" / "INTERMISSION", "NOW PLAYING FILLER"), which
feels amateurish and repeats information already obvious from the prompt.

## Fix

- Top-left now-playing badge uses "NOW PLAYING" instead of "FILLER MODE".
- Prompt card drops the "PARTY READY" / "INTERMISSION" badge and just shows
  "Pick your next song".
- Remove the duplicated "NOW PLAYING FILLER" block from the prompt card since
  the now-playing badge already shows the current song.

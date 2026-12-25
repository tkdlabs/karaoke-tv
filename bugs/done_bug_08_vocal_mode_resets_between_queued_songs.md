# bug_08: Vocal mode resets between queued songs

## Symptom
When a song is in the queue and playback transitions to the next song, the
selected vocal level (Off / Guide / Full) resets to the default setting instead
of keeping the level the user chose. Pitch should reset to 0 for the next song.

## Root cause
`MainActivity` wraps `PlayerScreen` in `key(song.id)`, so transitioning to the
next queued song disposes and recreates `PlayerScreen`. Its `vocalIndex` state
was remembered inside `PlayerScreen`:

```kotlin
var vocalIndex by remember { mutableIntStateOf(defaultVocalIndex) }
```

Recreating the composable reinitialized it from the default setting.

## Fix
- Hoist the vocal index to `MainActivity`, outside the per-song `key(song.id)`.
- Reset the vocal index to the configured default only when a fresh song session
  starts from the library; keep it across queue transitions.
- Make `PlayerScreen` take the vocal index as state and notify changes upward.
- Keep pitch state inside the per-song `PlayerScreen` so it resets to 0 between
  songs.

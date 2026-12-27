# Karaoke TV

[![Android CI](https://github.com/tkdlabs/karaoke-tv/actions/workflows/build.yml/badge.svg)](https://github.com/tkdlabs/karaoke-tv/actions/workflows/build.yml)

An Android TV client for the [tkdlabs/karaoke](https://github.com/tkdlabs/karaoke)
backend. Browse your karaoke library, play videos with pitch shifting and
vocal-level control, and sing along with synced lyrics.

## Features

- Song library with thumbnails and durations
- Search songs by title or artist, both in the library and during playback
- Playback queue: search while singing, queue upcoming songs, remove or clear
  queued songs without interrupting the current song
- Configurable filler song (a specific song, or a random song each 30-second
  clip): when the queue is empty, plays random fragments with audio crossfades
  and a prompt to pick the next song
- Alternating glitter-wave / star-twinkle / sparks + fade transition effects
  with synthesized bar chimes between songs, filler clips, and karaoke starts
  (configurable through hidden developer preferences)
- Pitch shifting from -3 to +3 semitones
- Vocal level switching: Off, Guide (25%), Full (100%)
- Two lyrics modes:
  - Pre-rendered video overlay (`overlay_lyrics` / `overlay_romanized`)
  - Native LRC rendering, with optional Korean romanization
- Seamless audio variant switching with a preloaded second player
- Structured playback diagnostics through `adb logcat`
- First-run backend setup; no hardcoded server address

## Requirements

- Android TV 11+ (API 30)
- A running [karaoke backend](https://github.com/tkdlabs/karaoke) on the same
  network, port `8001` by default
- Songs must have stems and audio variants generated in the backend before they
  appear as playable in the app

To build:

- JDK 17
- Android SDK 34 (`platforms;android-34`, `build-tools;34.0.0`)

## Build and install

```bash
./gradlew assembleDebug

adb connect <TV_IP>:5555
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or open the project in Android Studio.

A convenience wrapper is available:

```bash
./scripts/deploy.sh <TV_IP>
```

Release builds are unsigned by default. Add your own signing configuration before
distributing a release APK.

## Configuration

The app has no default backend address. On first launch, open **Settings** and
enter the backend URL, for example:

```text
http://192.168.1.50:8001
```

In the standard Android emulator, `10.0.2.2` is a special alias for the host
machine's loopback interface, so `http://10.0.2.2:8001` reaches a backend
running on the host. On a physical TV, use the host's LAN IP instead.
For a USB-connected device, `adb reverse tcp:8001 tcp:8001` lets you use
`http://127.0.0.1:8001`.

Settings are stored with Android DataStore and can be changed at any time.
**Filler Song** in Settings selects the song played in random 30-second
fragments when the queue empties. Choose **Random** to alternate to a random
playable song for each 30-second clip, or **Off** to return to the library
immediately instead.

## Remote controls

| Input | Action |
|---|---|
| D-pad up / down | Pitch up / down |
| D-pad left / right | Vocal level: Off → Guide → Full |
| OK (short press) / red / `L` | Cycle lyrics mode (video overlay mode only) |
| Hold OK | Open or close the search & queue panel while playing |
| Blue / Search / `S` / Onn YouTube button | Open or close the search & queue panel while playing |
| Media Next / right shoulder / `N` | Skip to the next queued song (queue panel also has a Skip button) |
| Back | Close search panel, leave player / filler mode / screen |
| OK / Search (filler mode) | Pick the next song while the filler is playing |

Holding OK works on remotes without colored buttons, such as the Onn 4K Plus
remote. On that remote the YouTube app button is also mapped to search; the
Netflix, Disney+, and Paramount+ buttons are intercepted globally by the TV
system and cannot be remapped by the app.

In the library, focus the search field and press OK to type a song or artist.
While playing, the search and queue panel slides in over the right third of the
screen and playback continues uninterrupted. Select a search result to add it
to the queue; select a queued song to remove it, or clear the whole queue. The
next queued song starts automatically when the current song ends.

If the queue is empty when a song ends and a filler song is configured, filler
mode plays random 30-second fragments of the filler song, crossfading between
different fragments. An overlay prompts you to pick the next song: search for a
song, or choose **Sing this song** to start the currently playing filler song.
Picking a song from filler plays a DJ vinyl scratch/spin-down transition before
restarting the chosen song from the beginning. Back returns to the library.

The on-screen HUD shows the current pitch, vocal level, lyrics mode, and queue
size, then hides after a few seconds.

## Backend API

The client uses the following karaoke backend endpoints:

```text
GET /api/songs
GET /api/songs/{id}/thumbnail
GET /api/songs/{id}/video/{variant}        # original | overlay_lyrics | overlay_romanized
GET /api/songs/{id}/variants/{pitch}/{vocal}  # pitch -3..3, vocal 0|25|100
GET /api/songs/{id}/lyrics?romanize=<bool>
```

## Architecture

- Kotlin + Jetpack Compose for TV
- Client-side song/artist search over the loaded library
- Playback queue stored in `MainActivity`, with a non-interrupting right-side
  search/queue panel in the player
- Media3 ExoPlayer: one muted video player, two audio players for variant
  preloading and switching (also used for filler-fragment crossfades)
- Retrofit + Moshi for the backend API
- DataStore Preferences for settings
- Coil for thumbnails

Playback keeps audio as the timing source. Video drift is corrected with small
playback-speed nudges; large divergence falls back to a seek.

## Security

The app enables cleartext HTTP so it can talk to a backend on a local network.
Use it only on a trusted network. If the backend is exposed outside your LAN,
put it behind HTTPS and configure the app with an `https://` URL.

## Development

- `bugs/` and `features/` contain project notes and history.
- CI builds the debug APK on every push and pull request.
- Playback diagnostics are available with:

  ```bash
  adb logcat -s KARAOKE_PERF
  ```

## License

MIT — see [LICENSE](LICENSE).

This project is a client for the karaoke backend and does not include media,
lyrics, or model weights. You are responsible for the content you play and for
clearing the necessary rights.

# feat_15: AI-generated video intro notice

## Description

The backend now exposes a `generated` boolean on every song, true for
AI-generated music videos. When a generated song starts playing, show a brief
non-interactive overlay that identifies the video as AI-generated. Add a setting
to turn the notice off.

## Acceptance criteria

- [x] `Song.generated` parses the API field and defaults to `false`
- [x] `showGeneratedIntro` setting persists in DataStore, default `true`
- [x] Settings screen has an on/off toggle for the notice
- [x] Generated songs show "AI GENERATED" / "Fictional performers" over the
      video for about 4 seconds, with a fade in/out
- [x] The overlay never intercepts D-pad or playback controls
- [x] Non-generated songs and the disabled setting render no overlay
- [x] Vocal modes and audio selection are unchanged

# feat_08: Settings screen layout and URL field polish

## Problem

The settings screen was a sparse single-column list that required scrolling on a
TV. The backend URL text was rendered in a dark default Material 3 color that
was barely readable against the dark background, navigating past the URL field
could pop up the on-screen keyboard, and a separate "Set" button was redundant.

## Changes

- Rework the screen into a compact two-column card layout that fits on a TV
  screen without scrolling:
  - Full-width Backend URL card at the top.
  - Default Vocal Level and Default Lyrics stacked in the left column.
  - Lyrics Source and Filler Song stacked in the right column.
- Move the Back button into a compact header row at the top.
- Display the saved backend URL as bright white text in a focusable card instead
  of an always-focused text field, so TV focus traversal never puts the user
  into the on-screen keyboard while moving through settings.
- Open a centered URL editor overlay when the URL card is activated. It has no
  Set button: press Done on the keyboard to normalize and save the URL, or Back
  to cancel. The keyboard opens only inside this editor.
- Handle OK on the editor field so the keyboard opens on key release and the
  same key press cannot type into the newly opened IME.

## Acceptance criteria

- [x] Backend URL text is bright and readable on the dark background
- [x] No Set button; valid URL changes save from the editor's keyboard Done action
- [x] D-pad navigation through settings moves between cards/buttons without
      opening the on-screen keyboard
- [x] OK on the URL card opens the URL editor and keyboard for editing
- [x] Settings fit on screen without scrolling and are organized in cards
- [x] Back button is reachable in the header

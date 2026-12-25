# feat_06: Remote-friendly search controls for Onn 4K Plus

## Problem

The player search/queue panel was bound to colored (`PROG_BLUE`), `SEARCH`, and
keyboard `S` keys. The Onn 4K Plus remote has none of the colored buttons, so
the panel cannot be opened from that remote during playback.

The Onn remote's streaming buttons are also largely unusable from the app:
Netflix, Disney+, and Paramount+ buttons are intercepted globally by the
system's privileged `GlobalReceiver` (`com.gretzky.GlobalKey`) before the
foreground app sees them, so an unrooted app cannot remap them. The YouTube
button maps to `KEYCODE_BUTTON_3` and is not intercepted in testing, so it can
be used as an in-app shortcut.

## Changes

- Long-press OK (`DPAD_CENTER`) while the player is open toggles the search &
  queue panel. A short OK press keeps the existing lyrics-mode cycling action.
  This works on any remote, including Onn 4K Plus.
- Also accept `KEYCODE_BUTTON_3` (Onn YouTube button) and `KEYCODE_GUIDE` where
  delivered to the app as additional search-panel shortcuts.
- Update the player HUD controls hint to advertise holding OK for search.
- Keep existing Blue / Search / `S` shortcuts for keyboards and other remotes.

## Acceptance criteria

- [x] Holding OK for ~500 ms in the player opens search & queue; short OK still
      cycles lyrics mode (video overlay mode only)
- [x] Releasing OK after a long press does not also cycle lyrics
- [x] YouTube (`BUTTON_3`) and Guide keys open the panel when delivered to app
- [x] Back/Blue/Search close the panel; playback continues uninterrupted
- [x] HUD hint mentions the remote-friendly search control

# bug_12: Theme subtitle shown under screen titles

## Symptom

The Settings and library headers display the active skin name and tagline
below the screen title (for example `Neon Party • Club lights & confetti`),
which is unnecessary UI clutter.

## Fix

Remove the skin subtitle from the Settings and library headers while keeping
the skin name/description in the Settings skin picker.

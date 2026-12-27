# bug_13: AI-generated notice overlaps filler prompt area

## Symptom

The AI-generated video notice is centered on screen, where it can clash with
the filler screen's "Pick your next song" prompt.

## Fix

Anchor the AI-generated notice to the top-right corner with padding in both the
normal player and filler player, keeping the center/bottom prompt area clear.

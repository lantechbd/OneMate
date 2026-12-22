# OneMate STATUS v0.1.394.1 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.394.md` still stands.

## What changed (fix)
- **Double tap did not bring the keys back** (`CalcScreen.kt`): after the keys were folded away (the dot right of the 0), a double tap on the display only reset the key size and the one-hand keyboard; the keys stayed hidden. New `resetLayout()` shows the keys again and then resets size and one-hand. Used by all three double-tap places of the calculator screen (display, hand dot, empty space around the keys).
- Version 0.1.394.1 (versionCode 570). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: fold the keys away, double tap the empty display: the keys come back at the standard size.
- The open list of `notes/ONEMATE_STATUS_v0.1.394.md` is unchanged.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

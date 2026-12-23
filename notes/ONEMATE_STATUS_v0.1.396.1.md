# OneMate STATUS v0.1.396.1 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.396.md` (and the earlier notes) still stands.

## What changed (fix)
- **No text box could be typed in (search boxes, names, notes).** Found the real cause: since v0.1.354.2 the root of the app (`MainActivity.kt`) dropped the focus after every tap that did not touch a number box, so a text box got the cursor and lost it the same moment; the keyboard never stayed. The changes of v0.1.382.1, v0.1.392 and v0.1.395.1 could not help.
- Now the root drops the focus only while a number box with the app keypad is being typed in (`KeypadGuard.anyPadFocused()`; every `NumberPadHost` registers its state). A tap on an empty place still closes the number keypad; a text box keeps its cursor and keyboard.
- Version 0.1.396.1 (versionCode 574). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: the mode page search, Settings search, History search, Khata search and the customer name box take letters; a number box of a tool still opens the app keypad and a tap on an empty place still closes it.
- Open list as in v0.1.394.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

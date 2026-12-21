# OneMate STATUS v0.1.362.1 (2026-12-21)
Error fix on top of 0.1.362 (the simple light look, light is the default). Everything in `notes/ONEMATE_STATUS_v0.1.362.md` still stands.

## What changed
- **Convert page: the "0" no longer shows through the hint.** Seen on the phone (screenshot of 0.1.362): the grey hint "Write a number" and the "0" of the calculator display underneath were drawn on top of each other. Cause: in 0.1.362 the Convert box was made see-through, so the calculator's own "0" below it showed. Fix: the box is painted in the page colour #F5F6F7 (still no visible box). One line in `KeyPages.kt` (`ConvertDisplay`, `ground`).
- **google-services.json is now inside both zips** (`app/google-services.json`, owner's order of 2026-12-21). It is still not in GitHub (`.gitignore`).
- Version 0.1.362.1 (versionCode 530).

## Not done / to check
- Not compiled here, not tested on a phone. Please check the Convert page: the hint must stand alone, with the result under it after you type.
- Not built yet (samples only, waiting for "final"): the three-dot menu (Menu, Khata, Camera, Sync, Screen capture, History, Account), the menu key in place of the mouse key, the rounded-rectangle keys (R1 / R2).
- Open questions: R1 or R2; where the mouse (tag) function goes; Electrical, Electronics and CNC pages have no sample of the new look; landscape and one-hand keyboards not checked.

## Switches
- Full zip: `onemate.measure=true`, `onemate.draw=true`. Lite zip: both `false`. `onemate.fonts=false` in both.

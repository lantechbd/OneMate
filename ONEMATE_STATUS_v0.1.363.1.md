# OneMate STATUS v0.1.363.1 (2026-12-21)
Error fix on top of 0.1.363. Everything in `notes/ONEMATE_STATUS_v0.1.363.md` still stands, except point 4 for the Basic and Convert number keys.

## What changed
- **Basic and Convert number and operator keys are round again** (as in 0.1.362). Only the equals key is a rounded rectangle. Seen on the phone (screenshot of 0.1.363): the owner wanted the lower keys round; the square 9 dp shape of sample Q1 was wrong for them. One place: `CircleKey` in `Components.kt` (the `squareLook` switch is removed).
- Unchanged from 0.1.363: three-dot menu, menu key in place of the mouse key, Convert big 0, small keys 6 dp, Scientific keys 6/7 dp, Expand keys 6 dp.
- Version 0.1.363.1 (versionCode 532). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled, not tested on a phone. Check Basic and Convert: lower keys round, `=` rounded rectangle.
- Open: whether the Scientific and Expand keys should also go back to round or stay at 6/7 dp; the two Scientific samples the owner mentioned never arrived; Electrical, Electronics and CNC pages have no sample; landscape and one-hand not sampled.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

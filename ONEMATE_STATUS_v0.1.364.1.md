# OneMate STATUS v0.1.364.1 (2026-12-22)
Error fix on top of 0.1.364. Everything in `notes/ONEMATE_STATUS_v0.1.364.md` still stands.

## What changed
- **Compile error fixed** (`CalcDisplay.kt`, `holdOneSecond`): `awaitEachGesture`, `awaitFirstDown` and `waitForUpOrCancellation` were called with the full package name, which Kotlin does not allow for these extension functions (and `withTimeoutOrNull` failed with them). They are now imported at the top of the file. Behaviour unchanged: holding the empty 0 for 1 second opens Paste, a plain tap does not.
- Version 0.1.364.1 (versionCode 534). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled here (the owner's build gave exactly these five errors in 0.1.364; no others were reported). Not tested on a phone: Expand bar, 3-dot menu, half-gap line, Convert 0, hold-to-paste.
- Open: SHIFT, Norm, backspace and `=` in one blue (sample E11 shown, waiting for "final" and the SHIFT-on shade); Scientific and Expand keys round or square; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

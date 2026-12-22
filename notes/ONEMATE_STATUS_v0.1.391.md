# OneMate STATUS v0.1.391 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.390.md` still stands.

## What changed
- **Basic one-hand keyboards, light look** (sample E116; `KeyRows.kt` `OneHandKeypad`, `CalcKeypad.kt`):
  - The joined pill rows are replaced by the small keys of the full Basic keyboard (`FnBasicPage`): four squares · undo · redo · ← · → · four squares (the right one opens the mode list; no mouse key), then ± ( ) % and AC M CE ⌫, separate white keys in the Basic colours.
  - Drawn at the ratio of the one-hand width (`scale = ONE_HAND_PILL_W / 340 dp`): key heights, gaps, icons and words shrink together.
  - Left hand: rows 2 and 3 mirrored (( ) % ± and ⌫ CE M AC); the operator column stays on the left as before.
  - New parameters with defaults: `FnBasicPage(..., state, scale = 1f, mirror = false)`, `BasicLightTopRow(..., scale = 1f)`, `BasicLightKey(..., height = 38.dp, ...)`, `OneHandKeypad(..., state = null)`. Call sites: `KeyPages.kt` (unchanged), `KeyRows.kt`, `CalcScreen.kt` (passes `state`).
  - The round number keys are unchanged (the equals key already has the soft blue).
- **Scientific side page marks** (asked by the owner): both colours twice as strong: moving part C7D9FB, track E3E6EB.
- Version 0.1.391 (versionCode 565). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: Basic one-hand right and left (both four-squares keys, arrows, small keys), and the Scientific side marks.
- The one-hand small keys are about 30 dp high; if they are hard to press they can be made taller.
- Open: text boxes that use the phone keyboard; the expression keypad and the Sheet keypad colours (if wanted); the rest of the component-page look; "Net:" in grey and no decimals in the Khata totals (if wanted); light style for the customer page; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks. Parked: the Settings search field.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

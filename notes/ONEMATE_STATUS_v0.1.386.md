# OneMate STATUS v0.1.386 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.385.md` still stands. Simple light look only.

## What changed
- **Four-squares keys the size of the Scientific page** (sample E99): `GridIcon` at 25 dp, stroke 1.5, on the Basic page and both Convert keys (`KeyPages.kt` `ConvKeyBox`; the round-corner `LightGridIcon` of v0.1.385 is gone).
- **Basic page, first row of small keys** (samples E101-B, E103; `CalcKeypad.kt` `BasicLightTopRow`, `BasicLightKey`):
  - Four squares · undo · redo · ← · → · four squares. The mouse key is no longer on the Basic page (it stays on Scientific).
  - The two four-squares keys are as wide as the Convert four-squares key; the four middle keys share the rest; gaps stay 8 dp; height stays 38 dp.
  - Left four squares: page chooser. Right four squares: the mode list (`ConvUi.openModes`), as on Convert.
  - ← → move the cursor one sign (`TextKeys.move`, `CalcAction.SetCursor`); held, they repeat after 0.42 s every 70 ms.
  - `FnBasicPage` has a new last parameter `state: CalcState? = null`; its one call site (`KeyPages.kt` `FnGrid`) passes it.
- **Equals key soft blue** (sample E105): `WhiteLook.EqSoft` E3ECFD with a blue sign (`WhiteLook.BlueDeep` 2F6FDB) on Basic, Scientific and the expanded keyboard (`KeyStyles.kt` eqBase / eqInk / face, `SciFullKeys.kt` `FullOperatorKey`). Other blue pills and switches keep `WhiteLook.Blue`.
- Version 0.1.386 (versionCode 559). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: the Basic first row (both four-squares keys, arrows tap and hold), the Convert four squares, the equals key on Basic, Scientific and Expand.
- Asked, sample next: the page chooser without the "Choose a page" title.
- Open: text boxes that use the phone keyboard; the expression keypad and the Sheet keypad colours (if wanted); the rest of the component-page look; "Net:" in grey and no decimals in the Khata totals (if wanted); light style for the customer page; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks. Parked: the Settings search field.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

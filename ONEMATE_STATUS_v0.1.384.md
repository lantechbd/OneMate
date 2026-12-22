# OneMate STATUS v0.1.384 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.383.md` still stands. Simple light look only.

## What changed
- **Number keypad of the value boxes, light look** (sample E95-B):
  - New `PadLook` object in `ToolPad.kt` holds the colours: digits white (`WhiteLook.Num`), edit keys light grey (`WhiteLook.Op`) with red signs (D93025) for delete, CE and AC, Next soft blue (E3ECFD) with a blue word and an arrow (2F6FDB), the last key (Solve, =) with a blue ring.
  - `ToolKeypadCompact` (`ToolParts.kt`): 14 dp corners, delete drawn as an icon, Next with an arrow. In the light look it sits on a sheet (`PadLook.Sheet`): round top corners (20 dp), a soft shadow and a small grip line.
  - The same keypad and colours everywhere a value is typed with the app's own keypad: every tool page (`GenericToolScreen.kt`, sheet reaches the screen sides), the pop-up keypad of number boxes (`NumberPad.kt`), the panel boxes (`ProSections.kt` `LabEditPad`), Matrix and Statistics (`ToolKeypad`), Base-N (`BaseNScreen.kt`), Equation (`EquationScreen.kt`) and the split AC/delete key (`SplitClearKey`).
  - Dark look, themes, skins and Keyboard 1 keep their old keypad.
- Version 0.1.384 (versionCode 557). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: a tool page with the keypad open, a pop-up number box, Matrix, Base-N, Equation.
- Text boxes that use the phone keyboard (names, search, notes) are unchanged. The expression keypad (Σ, ∫, SOLVE) and the Sheet page keypad keep their colours.
- Open: the rest of the component-page look (value boxes, result card, Circuit Lab, white graph, result picture buttons); "Net:" in grey and no decimals in the Khata totals (if wanted); light style for the customer page; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks. Parked: the Settings search field.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

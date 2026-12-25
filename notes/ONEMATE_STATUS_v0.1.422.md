# OneMate STATUS v0.1.422 (2026-12-26) — home keys, History dates, sideways Scientific light look
Everything in `notes/ONEMATE_STATUS_v0.1.421.md` (and the earlier notes) still stands.

## Changed (simple light look; sizes, gaps and positions unchanged unless named)
- P1: upright Basic, the right-end four squares (opens More) in Mate blue (CalcKeypad.kt `BasicLightTopRow`). Sideways Basic: the outer four squares of the first row open More, in Mate blue (`LandBasicScreen`).
- H1: the home icon beside the OneMate name: line 1.8 -> 1.4 (CalcDisplay.kt).
- HS1: History rows show the date before the time, "26 Dec 2026 · 12:56 AM" (Screens.kt `LightHistoryRow`).
- S2 / T1: sideways Scientific keys beside the numbers (`SciPad`, light layouts `SCI_PAD_RIGHT_LIGHT` / `SCI_PAD_LEFT_LIGHT`):
  - White keys with soft shadow; AC and backspace red, ( ) % ± Mate blue, the rest dark grey.
  - Scientific keys on the left: More (blue squares) · undo · redo / AC · CE · ⌫ / % · ( · ) / page chooser (grey squares) · M · ±.
  - Scientific keys on the right (left hand): undo · redo · More / ⌫ · CE · AC / ( · ) · % / ± · M · page chooser.
  - Mouse key removed from both (light look only).
- S3: sideways Scientific function block: panel background transparent; every key a white box with soft shadow (`FnKey` fill); DEG-RAD-GRAD box lifted (`AngleSwitch` lift); page dots replaced by the upright track lying down (ECEEF1, moving part C7D9FB).
- More box (`MorePill`, both sideways pages): soft blue (EqSoft) with Mate blue name and arrows.
- Dark look unchanged.
- Version 0.1.422 (versionCode 606).

## Waiting
- 64 Khata compact design: owner to pick K7-1 / K7-2 / K7-3, then "ফাইনাল".
- 75 Left-hand sideways Scientific: backspace stays pointing right unless the owner asks.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

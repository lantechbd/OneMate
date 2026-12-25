# OneMate STATUS v0.1.407 (2026-12-25)
Everything in `notes/ONEMATE_STATUS_v0.1.406.md` (base v0.1.397, and the earlier notes) still stands.

## What changed (light look only; the dark look is unchanged)
- **Load as a resistor** (owner picture load_resistor.png, `ResistorPanel.kt` `ResistorLightBody`, every page that uses `ResistorPanel`):
  - Big through-hole resistor drawing (`ResBandsDrawing`): tan body, grey leads, the value of each band above it on a thin line (4, 7, ×1, ±5%), its role under it (digit, digit, ×1, ±5%); digit and multiplier bands on the left part, tolerance on the right. SMD and other looks keep the old drawing.
  - Tiles Market value (E-series, nearest to the load) and Range; tiles Type and Watt (blue, a tap opens the same lists).
  - One white card: BANDS 3 · 4 · 5 · 6 and TOLERANCE ±1 · ±2 · ±5 · ±10 as rows of choices (±20 % shown for 3 bands).
  - POWER CHECK: W of the rating and %, bar green / amber above ⅔ / red above 100 %, mark at ⅔, chips "min" and "good ✓" that set the watt.
- **Source and load diagram** (owner picture source_load.png, `ComponentGraphs.kt` `OhmSchematicLight`, the Ohm diagram "resistor"): battery (+ red plates), switch S1, purple zigzag load, blue current arrows, pills 0.25 A blue / 12 V red / 48 Ω purple and 3 W orange; FORMULA I = V ÷ R and P = V × I with the numbers; tiles V A Ω W.
- **Fold sections** (`ProSections.kt` `ProFold`): pale grey panel (#F5F6F9) with a soft shadow, bigger title, a plain grey chevron instead of the amber ▸ / ▾, wider inner margin.
- Version 0.1.407 (versionCode 586). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled here. Check on the phone: the Ohm page (resistor card, diagram) and the Electrical page live circuit folds.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

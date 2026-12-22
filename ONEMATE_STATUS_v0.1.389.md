# OneMate STATUS v0.1.389 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.388.md` and `notes/ONEMATE_STATUS_v0.1.388.1.md` still stands.

## What changed
- **Value pill shadow** (sample E112-A4; `InfoPill.kt`): no border; one soft spread shadow (8 dp, darker than before) so the white pill stands off the white keys.
- **Expanded Scientific keyboard, light look** (sample E113; `SciFullKeys.kt`):
  - SHIFT: soft blue E3ECFD with a blue word (2F6FDB); while SHIFT is on, deep blue with a white word.
  - A switched-on key (Norm, Fix and the others): soft blue with a blue label and a blue corner label (was solid blue with white).
  - Backspace: soft blue with a blue sign (was solid blue with white).
- Version 0.1.389 (versionCode 563). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: the expanded keyboard (SHIFT off and on, Norm / Fix, backspace) and the value pill (hold a constant 2 s).
- Not changed (not asked): blue switched-on keys of the small Scientific keypad (INV, DEG / RAD / GRAD underline).
- Open: text boxes that use the phone keyboard; the expression keypad and the Sheet keypad colours (if wanted); the rest of the component-page look; "Net:" in grey and no decimals in the Khata totals (if wanted); light style for the customer page; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks. Parked: the Settings search field.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

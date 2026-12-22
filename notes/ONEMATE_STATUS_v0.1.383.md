# OneMate STATUS v0.1.383 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.382.md` and `notes/ONEMATE_STATUS_v0.1.382.1.md` still stands. Simple light look only.

## What changed
- **Expanded Scientific keyboard, even gaps** (samples E93, E94; `SciFullKeys.kt`):
  - The extra room between the groups of keys (after rows 3, 5, 7 and 8, added in v0.1.374) is gone: from the sin row down to the Norm / Sci / backspace row every row stands one gap (8.4 dp) apart, the same as two keys side by side.
  - Above the number pad (7 8 9 AC CE ÷) the room is two thirds of what it was: 13.2 dp instead of 19.8 dp.
  - The keyboard is shorter by that room; the answer area above it gets it, so the 0 and its dashed line sit lower and the number pad stays where it was.
- Version 0.1.383 (versionCode 556). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check the expanded keyboard on the phone: even gaps in the upper part, the smaller gap above 7, the place of the 0.
- Open: the rest of the component-page look (value boxes, result card, Circuit Lab, white graph, result picture buttons); "Net:" in grey and no decimals in the Khata totals (if wanted); light style for the customer page; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks. Parked: the Settings search field.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

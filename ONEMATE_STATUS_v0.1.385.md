# OneMate STATUS v0.1.385 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.384.md` still stands. Simple light look only.

## What changed
- **Mode page filters as tabs** (sample E96-B; `ModeSheet.kt`):
  - All, Favorite, Pin and Top are tabs like the Khata page: no pills. Favorite, Pin and Top keep a small icon (star, pin, bars).
  - The tab that is on is blue (2F6FDB) with a blue underline (4D8DF7, 2.5 dp, as wide as the tab); the others are grey (5F6368).
  - A thin line (E3E5E9) runs under the whole row. The open-all arrows stay at the end, without the white circle.
- **Convert page small keys like the Basic page** (samples E98, E98.1; `KeyPages.kt` `ConvKeyBox`):
  - Words (units, AC, abc, CE, the unit choosers) use the Inter font of the Basic keys; they were drawn in the system font and looked heavier.
  - The four-squares keys use `LightGridIcon`: smaller squares with round corners, a 4 px gap and the Basic stroke (20 dp, stroke 1.5).
  - The swap arrows are the size of the Basic undo / redo signs (22 dp, stroke 1.4).
  - Key heights, places and the place of the 0 are unchanged.
- Version 0.1.385 (versionCode 558). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: the mode page tabs (tap each one, the underline moves), the Convert page small keys next to the Basic page.
- Open: text boxes that use the phone keyboard; the expression keypad and the Sheet keypad colours (if wanted); the rest of the component-page look (value boxes, result card, Circuit Lab, white graph, result picture buttons); "Net:" in grey and no decimals in the Khata totals (if wanted); light style for the customer page; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks. Parked: the Settings search field.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

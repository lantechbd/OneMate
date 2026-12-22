# OneMate STATUS v0.1.390 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.389.md` still stands.

## What changed (`ModeSheet.kt`, light look only)
- **Top (most used)** (sample E114-A): a "MOST USED" heading and one light block of small tinted tiles, four in a row, as on the mode page; the three used most carry a small blue number 1, 2, 3. No grey line under it. The old 2 x 2 bordered boxes stay for the other looks.
- **Open-all view (the double arrow)** (sample E115): no longer the old big three-in-a-row tiles with solid icons. Now "ALL MODES", then every tool category and the tool lists of Engineering, Math formulas and Physics formulas, each under its own heading in the group colour, each in a light block of the same small tinted tiles (four in a row). Modes that are not ready yet come last, faded.
- New helpers: `LightSectionHead`, `LightTileBlock`, `LightToolTile`, `toolTintOwner` (each name checked: declared once in the source).
- A tool takes the colour of its category (or of the mode whose list holds it) through `lightTileColors`.
- Version 0.1.390 (versionCode 564). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: Top alone, the double-arrow view (scroll through all groups), a long press on a tile (Favorite / Pin menu), a tap on a tool.
- The sample's "Last 30 days" was left out: the app counts uses over all time (old counts are halved when one grows large), not over 30 days.
- With Top on, the mode groups still show under the Top block (as before).
- Open: text boxes that use the phone keyboard; the expression keypad and the Sheet keypad colours (if wanted); the rest of the component-page look; "Net:" in grey and no decimals in the Khata totals (if wanted); light style for the customer page; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks. Parked: the Settings search field.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

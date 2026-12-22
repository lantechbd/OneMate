# OneMate STATUS v0.1.381 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.380.md` still stands. All changes are for the simple light look; the dark look and the other Home looks are unchanged.

## What changed
- **Modes page (Home sheet)** (sample E84; `ModeSheet.kt` `LightModeGroups`, `LIGHT_GROUPS`, `lightTileColors`):
  - Search: a round grey field (`CatalogSearch(lightPill = true)`).
  - Chips: All, Favorite, Pin, Top (small; the chosen one soft blue), and the open-all arrows at the end.
  - The modes in four groups, each one light block: EVERYDAY (Basic, Scientific, Khata, Programmer, Measure), ENGINEERING (Electrical, Electronics, Mechanical, Civil, Engineering, CNC), SCIENCE & FORMULAS (Math formulas, Physics formulas, Mathematics), LIFE & WORK (Medical, Agriculture, Manual). A mode in none of them joins the group of its design group.
  - Four small tiles in a row: a soft-tinted icon box in the colour of the mode, the name under it; a small star or pin on marked tiles; long press marks as before; a mode with tools still opens them under its row.
  - The account picture without its white ring.
- **Inside a mode (catalog page)** (sample E85; `CatalogScreen.kt`, `PageTile.kt` `LocalLightTile`):
  - Bare back arrow and title; the search field shows when the search icon is tapped (or while there are search words).
  - Basic / Advanced as two tabs in a light block, the count small beside the name, the chosen one blue with a blue line.
  - The tiles (three in a row, no sub-categories, as before) inside one light block, each a soft-tinted icon box in the colour of the mode (green, red for Medical, teal for Agriculture, violet for Programmer) with the name under it.
- Version 0.1.381 (versionCode 552). `google-services.json` inside both zips, not in GitHub.

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools: Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header: all builds (`Features.pageWordsRow = false`, v0.1.365).
4. Mouse pad outlines: default off (`UiSettings.padStroke = false`, v0.1.368).
5. Word row of the expanded Scientific keyboard, light look (`Features.expandWordRow = false`, v0.1.369).

## Not done / to check
- Not compiled. Check on a phone: the Home sheet (groups, chips All / Favorite / Pin / Top, long press, a mode with tools opening under its row, the search); a mode page (tabs, the search icon, tiles and their small list numbers and Open tags, Medical note).
- Open: "Net:" in grey and no decimals in the Khata totals (if wanted); light style for the customer page; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks. Parked: the Settings search field (old white or E82).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

# OneMate STATUS v0.1.379 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.378.1.md` and `notes/ONEMATE_STATUS_v0.1.378.md` still stands. All changes are for the simple light look; the dark look is unchanged.

## What changed
- **Top menu bar, upright, light look** (samples E64, E65, E69, E71; `TopRow` in `CalcScreen.kt`, `lightPill`):
  - One size bigger: OneMate name 22 to 25.3 sp; header icons 18 to 21 dp (`hdSize`); account picture 21 dp.
  - The grid (More) key one more size (24 dp, `MoreChip` in `CalcDisplay.kt`) and right after the name, 10 dp from it.
  - All other icons in one white pill (FFFFFE, 26 dp high, round ends) at the right, thin lines (D6D9DE, 14 dp) between them, 32.5 dp per icon (narrower on small phones).
  - Order: Khata, camera, (ruler in Full), history, rotate, page capture, (page gear when added), account.
  - The rotate icon and its hint pulse are shared by the old chip and the new pill (`rotateFace`). Sideways screens and the dark look keep the old row.
- **Scan page, light look** (samples E72, E73-C; `ScanScreen.kt`):
  - Header: a bare back arrow and the title in Medium (`ToolHeader(plainBack = true)`, only the Scan page uses it).
  - White top card: blue viewfinder corners with an example sum and a scan line (the taken picture shows there once read), "Scan a written sum" and one line under it, then **Take a photo** (soft blue E3ECFD, blue words and camera) and **Gallery** (grey) side by side.
  - Three small tip cards: Good light, Crop close, One sum at a time.
  - White result card: Expression with its field, Answer line (= result), and **Use in the calculator** with a calculator icon (soft blue when there is a sum, grey before).
  - The Draw tab (Full build) and the dark look keep the old page.
- Version 0.1.379 (versionCode 550). `google-services.json` inside both zips, not in GitHub.

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools: Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header: all builds (`Features.pageWordsRow = false`, v0.1.365).
4. Mouse pad outlines: default off (`UiSettings.padStroke = false`, v0.1.368).
5. Word row of the expanded Scientific keyboard, light look (`Features.expandWordRow = false`, v0.1.369).

## Not done / to check
- Not compiled. Check on a phone: the menu bar on Basic, Scientific, Convert, Khata and a tool page (pill width on a small phone, the Full build with the ruler, the page gear); the rotate hint pulse inside the pill; the account highlight on the Account page.
- Scan page: take a photo and choose from the gallery (the picture shows in the frame), the answer line, Use in the calculator.
- Open: the same light style for History, Settings and the customer page; "Net:" in grey and no decimals in the Khata totals (if wanted); 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

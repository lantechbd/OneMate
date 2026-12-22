# OneMate STATUS v0.1.377 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.376.md` still stands. All changes are for the simple light look.

## What changed
- **Khata home page, light look** (samples E60-E63; `HomePageLight` and helpers at the end of `Khata.kt`). The dark look keeps the old page.
  - Like Google Drive: no bright white cards; blocks are a shade lighter than the page (F8F8FA) and stand 2 dp apart; Google green / red for money; thin words.
  - Header: bare back arrow, title in Medium (`Page(plain = true)` in `Screens.kt`; other pages unchanged), the chart button and a three-dot menu holding Help, How to use (video), Deleted customers, Select. While marking: All / Cancel as before.
  - Totals in one block with two halves (full amount, smaller type when long), then "N customers" and the net line.
  - Search: a round grey field with a magnifier.
  - One row of filters (All, Get, Give, Settled with their counts; the chosen one blue with a blue line) on the head of the list; the sort button at its end opens a small "Sort by" menu (Most due, Oldest due, Name (A-Z), Recent; the chosen one ticked).
  - Customer rows without the bin (a long press marks; the three-dot menu has Select); "27 days ago" without "Last:".
  - New customer: a soft amber button with a plus sign.
- **Small keys of the Scientific page** (sample E55; `FnFace` in `KeyRows.kt`, `SciPill` in `SciKeypad.kt`): grid, undo, redo 1.5 line, mouse 1.65, backspace 1.25; AC, M, CE Medium; ( ) ± % and the INV and S-D pills in Normal weight.
- **Dashed line under the menu row** only on the pages with a result box (Basic, Scientific, Convert): it is drawn only when no tool page is open (`toolOpen == null`). Khata, History, Settings and the tool pages have none.
- Version 0.1.377 (versionCode 547). `google-services.json` inside both zips, not in GitHub.

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools: Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header on Basic, Scientific, Convert, Expand: all builds (`Features.pageWordsRow = false`, v0.1.365).
4. Outlines (strokes) of the mouse pad and its wheel: default off (`UiSettings.padStroke = false`, v0.1.368).
5. Word row of the expanded Scientific keyboard (INV, DEG, RAD, GRAD, S-D, three-dot menu), simple light look (`Features.expandWordRow = false`, v0.1.369).
(Removed from view, not switched off: the bin on each Khata row in the light look; deleting goes through Select.)

## Not done / to check
- Not compiled, not tested on a phone. Check on the Khata page: the three-dot menu (each item), the sort menu (it stands at a fixed height, 222 dp from the top of the page body; with the help text, the due strip or the "choose a customer" banner shown it may sit a little off), marking and deleting, the search field, an empty khata.
- Open: the same light style for History, Settings and the customer page; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

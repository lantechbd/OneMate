# OneMate STATUS v0.1.372 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.371.md` still stands.

## What changed
- **Convert page**: the save icon at the top right of the display is shown only when something is written in the box (`text.isNotBlank()` in `ConvertDisplay`, `KeyPages.kt`). With an empty box (the plain 0) it is gone. All looks.
- Version 0.1.372 (versionCode 542). `google-services.json` inside both zips, not in GitHub.

## Phone result of v0.1.371 (user's screenshot, Convert page)
- The two dashed lines stand as planned: the top one under the menu row, the lower one about 6 dp above the keys. The amber edge dots are not drawn.

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools: Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header on Basic, Scientific, Convert, Expand: all builds (`Features.pageWordsRow = false`, v0.1.365).
4. Outlines (strokes) of the mouse pad and its wheel: default off (`UiSettings.padStroke = false`, v0.1.368).
5. Word row of the expanded Scientific keyboard (INV, DEG, RAD, GRAD, S-D, three-dot menu), simple light look (`Features.expandWordRow = false`, v0.1.369).
(Not a switch: the amber edge dots are invisible in the simple light look since v0.1.371; the controls still work.)

## Not done / to check
- Not compiled, not tested on a phone. Check: Convert with an empty box shows no save icon; after typing a number it appears and saves as before.
- Open: 3 dp corners for the small Scientific keypad or not; DEG / RAD / GRAD on the expanded keyboard; edge dots visible or not; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

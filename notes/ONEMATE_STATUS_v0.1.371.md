# OneMate STATUS v0.1.371 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.370.md` still stands.

## What changed (simple light look, upright screen; sample E35)
- **Basic, Convert and the small Scientific keypad** now have the two thin dashed grey lines of the expanded keyboard (`ExpandDashLine` in `CalcScreen.kt`): one 6 dp under the menu row, one 6 dp above the first key row (under the 0). The lower line is drawn only while the keys are shown.
- The small amber edge dots beside the display (fold the keys, drag to enlarge the keys, left-hand / right-hand keyboard) are **not drawn** in the simple light look, because they stood on the lower line. Their touch areas still work as before (`edgeInk`).
- Version 0.1.371 (versionCode 541). `google-services.json` inside both zips, not in GitHub.

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools: Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header on Basic, Scientific, Convert, Expand: all builds (`Features.pageWordsRow = false`, v0.1.365).
4. Outlines (strokes) of the mouse pad and its wheel: default off (`UiSettings.padStroke = false`, v0.1.368).
5. Word row of the expanded Scientific keyboard (INV, DEG, RAD, GRAD, S-D, three-dot menu), simple light look (`Features.expandWordRow = false`, v0.1.369).
(Not a switch: the amber edge dots are invisible in the simple light look since v0.1.371; the controls still work.)

## Not done / to check
- Not compiled, not tested on a phone. The offsets of the lower line come from screenshots (Basic / Convert 4 dp inside the display box, Scientific 2 dp under it): check that it stands 6 dp above the keys on each page, and that it does not cross the Convert box text.
- One-hand keyboard and enlarged keys: the lower line follows the display box, not the moved keys; check how it looks.
- Open: the same 3 dp corners for the small Scientific keypad or not; DEG / RAD / GRAD on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape check; phone results of 0.1.368 to 0.1.370.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

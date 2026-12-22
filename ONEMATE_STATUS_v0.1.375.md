# OneMate STATUS v0.1.375 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.374.md` still stands.

## What changed
- **Amber edge dots back on Basic and Convert** (sample E46, all looks): v0.1.371 had hidden them in the simple light look by mistake; the user had asked only for the expanded keyboard. (`edgeInk` and the two hand dots in `CalcScreen.kt`.)
- **Small keys of the Basic page, simple light look** (samples E49, E51; `FnFace` in `KeyRows.kt`, only when Scientific is off):
  - four squares (home) 1.34 times its old size, mouse 1.06 times; undo, redo, backspace keep their size;
  - thinner lines: grid 1.15, undo / redo / backspace 1.4, mouse 1.5 (were 1.7 / 2 / 1.9 / 2.2);
  - AC, M and CE in Medium weight (were SemiBold). ±, (, ), % unchanged.
- **Top row icons, simple light look, every page** (sample E50, choice A): all icons 18 dp with a 1.6 line (`hdSize`, `hdLine`); new rounded drawings for the four squares, the camera, the page capture and the history (`HeaderIcons` in `CalcScreen.kt`; used in `TopRow`, `MoreChip` in `CalcDisplay.kt`, `SnapSlot` in `ScreenSnap.kt`). The ledger, rotate (with its red slash), ruler, gear and person icons keep their drawing at the new size and line. The OneMate name and the account picture are unchanged.
- Version 0.1.375 (versionCode 545). `google-services.json` inside both zips, not in GitHub.

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools: Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header on Basic, Scientific, Convert, Expand: all builds (`Features.pageWordsRow = false`, v0.1.365).
4. Outlines (strokes) of the mouse pad and its wheel: default off (`UiSettings.padStroke = false`, v0.1.368).
5. Word row of the expanded Scientific keyboard (INV, DEG, RAD, GRAD, S-D, three-dot menu), simple light look (`Features.expandWordRow = false`, v0.1.369).

## Not done / to check
- Not compiled, not tested on a phone. Check: the four edge dots of Basic and Convert (two of them stand at the ends of the lower dashed line); the size of the home and mouse icons; the thinner lines; the top row icons on every page.
- Open: thin lines also for the small Scientific keys or not; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

# OneMate STATUS v0.1.370 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.369.md` still stands.

## What changed
- **List of pages** (`PageChooserSheet` in `ElectricalHome.kt`, every place it opens): a fourth row. Left: **Khata** (opens the Khata). Right: the **theme switch**: it shows "Dark" with a moon in the light theme and "Light" with a sun in the dark theme; a tap changes the theme (`UiSettings.setDark`). Both are handled in `goPage` (`CalcScreen.kt`) under the words "khata" and "theme". Sample E30.
- **Scientific keypad (small), simple light look**: the gap beside the 12 small keys (the mouse row and the AC row) is 6 dp, the same as the gap between the two rows (was 2 dp; `KeyRows.kt`). The page dots under the function keys stand 3 dp lower, in the middle between the last function row and the small keys (`SciKeypad.kt`). Sample E31.
- **Expanded Scientific keyboard, simple light look**: every key is half as round (3 dp, was 6 dp; `keyR()` in `SciFullKeys.kt`). Sample E34.
- **Dashed lines of the expanded keyboard**: the right end is 0.5 dp shorter, to end at the edge of the last key.
- Version 0.1.370 (versionCode 540). `google-services.json` inside both zips, not in GitHub.

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools: Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header on Basic, Scientific, Convert, Expand: all builds (`Features.pageWordsRow = false`, v0.1.365).
4. Outlines (strokes) of the mouse pad and its wheel: default off (`UiSettings.padStroke = false`, v0.1.368).
5. Word row of the expanded Scientific keyboard (INV, DEG, RAD, GRAD, S-D, three-dot menu), simple light look (`Features.expandWordRow = false`, v0.1.369).

## Not done / to check
- Not compiled, not tested on a phone. Check: the list of pages has 8 tiles and fits the screen; Khata opens; Dark / Light switches (the light look described here belongs to the light theme, so after "Dark" the pages show the dark look); the small Scientific keys and the dots; the key corners of the expanded keyboard.
- The expanded keyboard of the light look still has no DEG / RAD / GRAD switch and no S-D word (see v0.1.369).
- Open: the same corner radius for the small Scientific keypad or not; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks; phone result of 0.1.368 (mouse pad).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

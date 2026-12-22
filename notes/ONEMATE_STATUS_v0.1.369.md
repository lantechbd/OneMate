# OneMate STATUS v0.1.369 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.368.md` still stands. All changes below are for the simple light look (`WhiteLook.on`) only.

## What changed
### Expanded Scientific keyboard (samples E24, E27, E28, E29)
- The word row INV, DEG, RAD, GRAD, S-D and the amber three-dot menu are switched off (`Features.expandWordRow = false`; not deleted).
- Two thin dashed grey lines (`ExpandDashLine` in `CalcScreen.kt`: 0.6 dp thick, dash 5.5 dp, gap 4.5 dp, as wide as the key rows): one 6 dp under the menu row, one 6 dp above the keys.
- The big number is three quarters of its size here (33 sp, was 44 sp) and stands 6 dp above the lower line (`CalcDisplay.kt`).
- The collapse sign (bottom left) stands lower: its foot is level with the foot of the number.
- The amber dot right of the 0 is gone on this keyboard.
- SHIFT, the switched-on key (Norm / Fix / Sci ...), backspace and `=` have the same blue (`WhiteLook.Blue`), white ink. SHIFT is a deeper blue (`WhiteLook.BlueDeep`) while it is on.
- SHIFT + the right-arrow key opens the list of pages (Basic, Scientific, Convert, Electrical, Electronics, CNC: `PageChooser.show()`); it was the More page.
- The grey line of v0.1.364 "half-way down the gap" stood in a box without height and was never drawn; it is removed.

### Menu row (all pages)
- The account picture is smaller (20, was 26), about as tall as the tallest icon.

### Basic, Scientific, Convert (sample E13)
- The gap under the 0 is halved: bottom padding Basic 24 -> 5 dp, Scientific 24 -> 2.5 dp, Convert box 28 -> 9 dp.

Version 0.1.369 (versionCode 539). `google-services.json` inside both zips, not in GitHub.

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools: Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header on Basic, Scientific, Convert, Expand: all builds (`Features.pageWordsRow = false`, v0.1.365).
4. Outlines (strokes) of the mouse pad and its wheel: default off (`UiSettings.padStroke = false`, v0.1.368).
5. Word row of the expanded Scientific keyboard (INV, DEG, RAD, GRAD, S-D, three-dot menu), simple light look (`Features.expandWordRow = false`, v0.1.369).

## Not done / to check
- Not compiled, not tested on a phone. The dp values come from measuring screenshots, so the three 6 dp gaps and the foot line of the sign may be 1-2 dp off: check on the phone.
- With the word row off, the expanded keyboard of the light look has no DEG / RAD / GRAD switch and no S-D word; INV is the SHIFT key. They are reachable on the small Scientific keyboard. Decide whether keys are needed here.
- Open: Scientific and Expand keys round or square; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks; phone result of 0.1.368 (mouse pad).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

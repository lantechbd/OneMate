# OneMate STATUS v0.1.373 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.372.md` still stands. All changes are for the simple light look.

## What changed
- **Lower dashed line on Basic, Convert and the small Scientific keypad** (sample E37): the gap between the foot of the 0 and the keys is shared 3 : 2, three parts above the line and two under it. Basic / Convert: the line stands 8 dp above the keys (was 6 dp); Scientific: 9.5 dp above the strip (was 7 dp). The 0 and the keys did not move. The expanded keyboard keeps its line (6 dp above the keys).
- **Dashed lines, all four keyboards** (sample E38): half as strong (`WhiteLook.ExpandLine` C7CBD1, was 9AA0AA).
- **Function keys of the small Scientific keypad and of the expanded keyboard** (samples E39, E41): white like the small keys of Basic (`WhiteLook.Fn` FFFFFE, was E6E9F0). The blue keys (SHIFT, the switched-on key, backspace, =) and the grey operator keys are unchanged.
- **DEG / RAD / GRAD strip** (sample E40, choice 3): the strip is white (`WhiteLook.Chip`); the unit that is on has no box, its word is blue with a short blue line under it (`AngleSwitch` in `SciKeypad.kt`).
- Version 0.1.373 (versionCode 543). `google-services.json` inside both zips, not in GitHub.

## Decided, nothing to build
- Norm and SHIFT keep the solid blue with white ink (the three options of sample E42 were rejected).

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools: Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header on Basic, Scientific, Convert, Expand: all builds (`Features.pageWordsRow = false`, v0.1.365).
4. Outlines (strokes) of the mouse pad and its wheel: default off (`UiSettings.padStroke = false`, v0.1.368).
5. Word row of the expanded Scientific keyboard (INV, DEG, RAD, GRAD, S-D, three-dot menu), simple light look (`Features.expandWordRow = false`, v0.1.369).
(Not a switch: the amber edge dots are invisible in the simple light look since v0.1.371; the controls still work.)

## Not done / to check
- Not compiled, not tested on a phone. Check: the lower line on the three pages; the white function keys have no shadow (the small white keys under them have one), so the two blocks may look slightly different; the blue line under DEG / RAD / GRAD.
- Open: 3 : 2 line and DEG / RAD / GRAD on the expanded keyboard; 3 dp corners for the small Scientific keypad; edge dots visible or not; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

# OneMate STATUS v0.1.374 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.373.md` still stands.

## What changed: expanded Scientific keyboard sorted (sample E45, all looks)
No key was added or removed; only places changed (`buildFullRows` and `SciFullKeypad` in `SciFullKeys.kt`).
- Rows 1-3 trigonometry, angles and powers (as before).
- Rows 4-5 logs and number tools: ln log EXP logb n! nPr / mod floor GCD RanInt a b/c ÷R.
- Rows 6-7 memory, functions, solve, complex: STO A D X f1 f3 / f5 f7 CALC Re i conj (Re, i, conj side by side now).
- Row 8 statistics: n Σx² σx minX Σy Σxy (no longer mixed with the constants).
- Rows 9-13 constants k ... Rk, then Norm, Sci and backspace at the end of row 13.
- Number pad in the usual order: 7 8 9 AC CE ÷ / 4 5 6 ( ) × / 1 2 3 → ← − / SHIFT 0 . % = +. The second functions stay with their keys (→ page list, ← M, ( undo, ) redo).
- Simple light look only: 3 dp more room between the groups (before rows 4, 6, 8, 9 and before the number pad).
- Version 0.1.374 (versionCode 544). `google-services.json` inside both zips, not in GitHub.

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools: Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header on Basic, Scientific, Convert, Expand: all builds (`Features.pageWordsRow = false`, v0.1.365).
4. Outlines (strokes) of the mouse pad and its wheel: default off (`UiSettings.padStroke = false`, v0.1.368).
5. Word row of the expanded Scientific keyboard (INV, DEG, RAD, GRAD, S-D, three-dot menu), simple light look (`Features.expandWordRow = false`, v0.1.369).
(Not a switch: the amber edge dots are invisible in the simple light look since v0.1.371; the controls still work.)

## Not done / to check
- Not compiled, not tested on a phone. Check every key of the new pad (digits, AC, CE, brackets, arrows, %, =) and the second functions with SHIFT; check that the extra group gaps leave enough room for the display on a small phone.
- Open: 3 : 2 line and DEG / RAD / GRAD on the expanded keyboard; 3 dp corners for the small Scientific keypad; edge dots visible or not; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

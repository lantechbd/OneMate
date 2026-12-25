# OneMate STATUS v0.1.418 (2026-12-25) — Electronics and CNC pages in the Electrical style (samples X2, C1)
Everything in `notes/ONEMATE_STATUS_v0.1.417.1.md` (and the earlier notes) still stands.

## Electronics page (light look) — sample X2
- Title "Electronics" / "ইলেকট্রনিক্স" (was "Electronics board"): the header box now has room for all six icons (warning, download, pages, ?, globe, mouse), as on Electrical.
- **1 Board**: the parts, the tool bar, the board, the picked part and the buttons sit in one numbered white card (`ProFold`, open at the start). The body is a local `boardBody` lambda; the dark look and the full-screen board call it as before.
- `BoardProCards` numbers the rest from 2 in the light look: This resistor (when a resistor is picked), Load on every part (only when it has rows; `stressRows()` split out), Circuit diagram of the board, Circuit Lab, Battery life, then `ProSections(numFrom)` (Source and load diagram, Graph, Safe choices, Protection, Running cost, UPS) and `ProResultFold` last. All open at the start; numbers close up when a section is not shown.
- Section list for the export (`SectionSink`), as on Electrical.
- White boxes with a light shadow instead of grey: part tiles, Examples tile, tool bar, menus, number boxes, small buttons (chosen one soft blue), the board itself, example rows.

## CNC page (light look) — sample C1
- Numbered white sections, open at the start (the open state is not saved in the light look): 1 Machine, material and bit (machine type + machine / material / bit lists, new `CncSection`), 2 Cut, 3 Live cut, 4 Feeds and speeds, 5 Everything CNC, 6 More CNC tools, 7 Reference only. Laser and own types: the numbers follow what is shown.
- `CncFold(num)`, `CncCard(modifier)`, new `Modifier.sectionMark(num, title)` (ProSections.kt) for the export list; section list for the export.
- White with a light shadow instead of grey: cards, dropdown boxes and their menus, value / name / shown boxes, pills (chosen soft blue; red and green tones keep their colour), Everything CNC tiles.
- The "new type" card now stands under section 1 (it used to stand between the type and the machine lists).

- Dark look unchanged on both pages.
- Version 0.1.418 (versionCode 601).

## Open
- #49 bar tracks / divider lines / empty tick fill; #33 PIN 4 rule; #44 RCCB/RCBO marks; #16 dark-look doubles; #12 delete branch "discarded-v0.1.403-404".

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

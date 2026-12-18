# OneMate STATUS v0.1.316.1 (2026-12-19)
Fix on top of v0.1.316: the Electronics page did not scroll to its end.
- `ui/ElectronicsBoard.kt`: the info panel under the board (picked part, tips, Examples/Clear/Truth table/PCB/Tools buttons, examples list, truth table) had a fixed 168 dp height with its own inner scroll, which took the drag and stopped the page. The fixed height and inner scroll are gone; the whole page scrolls, and 96 dp of room is left under the last line.
- Not compiled, not tested on a phone. Version 0.1.316.1 (versionCode 469).

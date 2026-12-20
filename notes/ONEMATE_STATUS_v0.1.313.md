# OneMate STATUS v0.1.313 (2026-12-19)
K-10 step 4 (SVG and rule check) on top of v0.1.312. This closes K-10 (items 9 to 12).

- New `engine/PcbSvg.kt`: the board as one SVG at real size (1 unit = 1 mm, width/height in mm): groups for outline, bottom copper, top copper, vias, pads (with drill holes) and silk names. "Save SVG" in the PCB view writes it to Downloads/OneMate (phones with Android 10 or newer) or opens the share sheet.
- New `engine/PcbRules.kt` and the "Check" button: copper gap at least 0.15 mm (pad, trace, via against another net; below 0 is reported as a short cut), copper at least 0.5 mm from the board edge, nets not joined, top trace on a one layer board, trace outside the board. Findings are listed (first four, then "and N more") and ringed red on the board. A save of the SVG also runs the check and tells how many problems it found. The numbers are plain defaults, not those of a particular board maker; the maker's own check stays the last word.
- Router (0.1.311 code) now keeps traces 0.7 mm from the board edge and does not put a via next to a pad of another net, so its own result should pass the check; untested.
- Annular ring of pads (0.45 mm) and vias (0.3 mm) is fixed by design, not checked.
- Not compiled, not tested on a phone. Version 0.1.313 (versionCode 465). Two zips (Full and Lite).
- Next on the PCB line: K-11 Gerber and drill files (item 13), 6 layers still parked.

## v0.1.313 (2026-12-19)
- Done: PCB step 4, SVG and rule check; K-10 closed.

# OneMate STATUS v0.1.309 (2026-12-19)
On top of v0.1.308.1: the layout of the three page-word pages, the board handle and the board full screen (from the round 3 pictures).

- Electronics, Electrical and CNC pages: the row of page words now stands right under the OneMate row (as on Basic), then the title row. The back arrow is gone on these three pages (`ToolHeader(showBack = false)`); the title stands at the left. The download icon and the warning icon are the same `ToolHeader` ones as on Electrical (page export). System Back still works. The old Share/Download buttons at the bottom were already gone (v0.1.300.1).
- Electronics board: a thin handle under the board. Pulling it down makes the board longer (the page scrolls); pulling it down to the end opens the full screen; pulling it up gives the old size back.
- Full screen icon at the top right of the board (a cross while in full screen). In full screen only the board and the tool row show, and the OneMate row on top is hidden (`BoardFull.on`, read in `CalcScreen.kt`). The system Back key leaves it. The tool row (Move, Wire, Cut, Probe, Pan, Scope, Play, Undo, zoom) stays above the board, not under it as in the picture.
- Not compiled, not tested on a phone. The handle uses the root position of the pointer; if it jumps on the phone, report it (fix as 0.1.309.1).
- Version 0.1.309 (versionCode 460). Two zips (Full and Lite).

## v0.1.309 (2026-12-19)
- Done: page words under the OneMate row, no arrow on three pages, board handle, board full screen.

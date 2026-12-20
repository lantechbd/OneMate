# OneMate STATUS v0.1.325.1 (2026-12-19)
Error fix on v0.1.325: the board area was still enlarged by the full-page zoom (only its gestures were free).
- The board box now has `unzoomedInZoom()` (ui/AppZoom.kt, used in ui/ElectronicsBoard.kt): while the page is zoomed it is shrunk back by the same factor around its middle, so it keeps its 100 % size and the board uses only its own zoom. The rest of the page still takes the full-page zoom. Touches inside the board keep working (the layer transform is part of hit testing).
- Not compiled, not tested on a phone. versionCode 482. Mouse (item 40) still not in.

# OneMate STATUS v0.1.325 (2026-12-19)
On top of v0.1.324, from the approved sample OneMate-UI-header-amber-round2.
- The one-box header (warning, download, home, ?, globe) is now on Electronics, Electrical and CNC; warning, download and home are amber, ? and globe white (ui/ToolParts.kt oneBox; ElectricalHome.kt and CncHome.kt pass oneBox = true). The warning is always amber (warnLit is no longer used for colour).
- Electronics: the Examples tile sits in the parts grid just left of Logic (ui/ElectronicsBoard.kt, examplesFitInGrid); the bottom-row Examples button is shown only when the grid has no room or the board is full-screen.
- Not compiled, not tested on a phone. versionCode 481. Mouse (item 40) still not in.

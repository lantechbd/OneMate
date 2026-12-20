# OneMate STATUS v0.1.354.4 (2026-12-19)
Fix: one finger dragged up/down on the Electronics page scrolls the page again, also when the finger starts on the board.
- Cause: the board drawing took every touch (even where it had nothing to do), so the page scroll never saw the drag.
- `ui/ElectronicsBoard.kt`: with the Move tool, a finger put on an empty place of the board (no part, no wire corner or wire under it, not a double-tap drag) is no longer taken; the page scroll gets it. A finger on a part or wire still moves it; Wire, Pan, Cut and Meter tools still keep their touches. Two-finger board zoom/move unchanged.
- Tested: bracket balance 0/0 only. Not compiled, not tested on a phone.
- Version 0.1.354.4 (versionCode 517).

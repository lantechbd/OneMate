# OneMate STATUS v0.1.328 (2026-12-19)
Item 54: the word "Menu" is back in the Expand Scientific bar, right after S-D.
- `ui/SciFull.kt`: `SciFullBar` adds `FullWord(t("Menu","মেনু"))` after S-D; amber while `SciUi.menu` is on, otherwise white; tap area at least 48 dp wide (`FullWord` got `minWidth`). A tap runs `onMenu` (toggles the menu row, as before).
- It is not at the right end any more, so it does not cover the save mark of the answer box (the reason it was removed in 0.1.288.2).
- Nothing else changed. Items 46-48, 51-53 are not in this build (53 waits for the owner's final).
- Not compiled, not tested on a phone. Bracket balance of SciFull.kt checked.
- Version 0.1.328 (versionCode 485).

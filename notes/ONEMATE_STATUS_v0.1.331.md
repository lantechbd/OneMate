# OneMate STATUS v0.1.331 (2026-12-19)
Item 46: the Electronics tool buttons are a menu bar (`ui/ElectronicsBoard.kt`).
- Move, Wire, Cut, Probe, Pan, Scope are words in one slim rounded bar (the open or active word is amber). Move opens a drop-down under the word: Move part, Turn, Flip, Remove (the last three act on the picked part and are grey when nothing is picked). Probe and Pan switch on with one tap and off (back to Move) with the next tap; Scope switches on and off as before; Wire and Cut work as before.
- Turn and Flip code moved into local functions `turnPart` / `flipPart`, used by both the panel buttons and the Move menu (same behaviour as before).
- New composables `BdMenuWord` and `BdMenuItem` (drop-down is a `Popup` anchored under the word, closes on a tap outside). Pause/Undo/zoom/Sound buttons are unchanged and stay to the right of the bar.
- The Wire drop-down (Draw / Move / Bend / Straighten / Delete) comes with item 47 (v0.1.332).
- Not compiled, not tested on a phone. Bracket balance checked.
- Version 0.1.331 (versionCode 488).

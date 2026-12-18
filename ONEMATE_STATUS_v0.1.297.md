# OneMate STATUS v0.1.297 (2026-12-19)
On top of v0.1.296, asked by the owner on 19 December. Two zips (Full and Lite), which differ only in `gradle.properties`.

- K-20 Basic small keys (`FnBasicPage` in `ui/CalcKeypad.kt`): corner 6.5 dp (half of the first 13 dp; sample `OneMate-Basic-small-keys-corners-round2.png`, row "Half"). The same as the Convert keys.
- K-21 The four squares on the keyboards:
  - The key with the four squares on the Basic and the Scientific keyboards (all layouts, also Expand; `FnId.SWITCH` in `fnAction`, `ui/KeyRows.kt`) and the LEFT corner key of the Convert page open the chooser of pages now: a small list Basic, Scientific, Convert, Electrical, Electronics; the open page is amber; a tap goes to that page (`PageChooser`, `PageChooserSheet` in `ui/ElectricalHome.kt`, drawn in `ui/CalcScreen.kt`, uses `goPage`). Before, these keys opened the home menu (Modes).
  - The RIGHT corner key of the Convert page opens the home menu (Modes), as the home button of the top bar does. Before, it floated the field tiles over the answer box; nothing on the keyboard opens those tiles now (`ConvUi.fields` stays in the code).
- The chooser closes by a tap beside the list; the system Back key does not close it yet.
- Not compiled, not tested on a phone. No build since v0.1.285 has been reported back by the owner.
- Version 0.1.297 (versionCode 443).

## Earlier
- v0.1.296: Convert corner keys solid black with amber sign; Basic small key corners 9.75 dp. v0.1.295: Basic small keys in solid colours (sample D).
- v0.1.294: K-12 ring of five pages by swipe, page words on the two full pages, open page word amber.
- v0.1.293: examples, damage pictures. v0.1.292: ground marks, junction dots. v0.1.291: K-6 gates and controller board.
- v0.1.290: Tools panel (K-7), "why?", Probe, Flip, Pause. v0.1.289: Undo, zoom and Pan, wires follow a turn.
- v0.1.288.2: "Menu" word removed from the Expand Scientific row. v0.1.288: Electronics board. v0.1.287: Electrical page. v0.1.286: Expand swipe, Convert keys, page words.

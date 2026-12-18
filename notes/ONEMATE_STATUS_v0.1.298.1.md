# OneMate STATUS v0.1.298.1 (2026-12-19)
Fix on top of v0.1.298. Two zips (Full and Lite), which differ only in `gradle.properties`.

- Rule of the owner (19 December): in the rows of page words only the open page is amber; all other words keep the grey they had (`GColors.TabText` at half strength), and nothing about them is changed unless he says so. `PageWords` (the row on the Electrical, Electronics and CNC pages) had its own grey and a bold open word since v0.1.294; it uses the grey and the weight of the calculator row now.
- CNC page: design sample `OneMate-CNC-page-round1.png` shown to the owner (job by drag and drop of four cards: machine, material, bit, cut; live cut picture; Auto; warning with ways out to tap; router / laser; tiles; shelf; data of machines and bits to be added by the owner later). Nothing of it is built; the page in the app is still the place holder. Build after the owner says "final".
- Not compiled, not tested on a phone. No build since v0.1.285 has been reported back by the owner.
- Version 0.1.298.1 (versionCode 445).

## From v0.1.298
- K-23 A sixth page word, "CNC", to the right of Electronics: in the row over the answer box (`ModeWords` in `ui/KeyPages.kt`), in the row of the full pages (`PageWords`) and in the chooser of pages (`PageChooserSheet`).
- The word opens a new page `cnchome` (`CncHomeScreen` in `ui/ElectricalHome.kt`, routed in `ui/CalcScreen.kt`): header, the row of page words with CNC in amber, and the line "This page is being prepared". The owner will set out the content of the page later; nothing else is on it.
- CNC is NOT in the ring of the sideways move: the ring is still Basic - Scientific - Convert - Electrical - Electronics - Basic. To be decided when the page is made.
- `goPage` knows "cnc"; the words of the calculator row call `goPage` now.

## Earlier
- v0.1.297: page chooser on the four-square keys (left), home menu on the right Convert corner key, Basic small key corners 6.5 dp.
- v0.1.296: Convert corner keys solid black with amber sign. v0.1.295: Basic small keys in solid colours (sample D).
- v0.1.294: K-12 ring of five pages by swipe, page words on the two full pages, open page word amber.
- v0.1.293: examples, damage pictures. v0.1.292: ground marks, junction dots. v0.1.291: K-6 gates and controller board.
- v0.1.290: Tools panel (K-7), "why?", Probe, Flip, Pause. v0.1.289: Undo, zoom and Pan, wires follow a turn.
- v0.1.288.2: "Menu" word removed from the Expand Scientific row. v0.1.288: Electronics board. v0.1.287: Electrical page. v0.1.286: Expand swipe, Convert keys, page words.

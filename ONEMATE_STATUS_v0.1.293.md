# OneMate STATUS v0.1.293 (2026-12-19)
Part of K-8 on top of v0.1.292 (`ui/ElectronicsBoard.kt` only). Two zips (Full and Lite), which differ only in `gradle.properties`. Third of the ten builds in a row the owner gave leave for on 19 December.

- Examples: the "Sample" button is now "Examples" and opens five ready boards (`BoardStore.examples()`): LED and switch; two LEDs side by side; voltage divider; AND gate with two switches; running light with the controller board. A tap puts one on the board; Undo brings the old board back. The two analog examples new in this build were run through the Python mirror (14.97 mA per LED; 4.5 V at the middle of the divider).
- Damage pictures: smoke rises over an LED above 1.5 x its rated current; a resistor above its watt rating glows in a slow beat.
- Still open of K-8: scope (needs time steps: charging curve, AC), sensors (LDR, thermistor, potentiometer), sharing a board.
- K-12 (swipe to the two pages) is held for a decision of the owner: the keypad pages turn in a ring Basic - Scientific - Convert - Basic (`ui/PageFlip.kt`), and the board page uses sideways moves itself, so where the two pages come into the ring, and how one swipes back, has to be chosen first.
- Next: K-10 in four steps (board outline and footprints, auto-route, manual route and layers, SVG and rule check), then K-11.
- Not compiled, not tested on a phone. No build since v0.1.285 has been reported back by the owner.
- Version 0.1.293 (versionCode 438).

## Earlier
- v0.1.292: ground marks, junction dots. v0.1.291: K-6 gates and controller board with step program and code.
- v0.1.290: Tools panel (K-7), "why?", Probe, Flip, Pause. v0.1.289: Undo, zoom and Pan, wires follow a turn.
- v0.1.288.2: "Menu" word removed from the Expand Scientific row; only the two words over the answer box open the new pages.
- v0.1.288: Electronics board, first step. v0.1.287: Electrical page. v0.1.286: Expand swipe, Convert keys, page words.

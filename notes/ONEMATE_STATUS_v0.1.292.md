# OneMate STATUS v0.1.292 (2026-12-19)
Rest of K-9 on top of v0.1.291. Two zips (Full and Lite), which differ only in `gradle.properties`. Second of the ten builds in a row the owner gave leave for on 19 December (v0.1.291 was the first).

- Ground mark: new kind GROUND with one pin (`BoardPart.pins` has one entry; `spanX` 0). All ground marks of a board are one point (joined in `CircuitSolver.solve` by 0.001 ohm branches). With a ground mark on the board, the gates and the probe take that point as their zero; without one, the minus of the first battery, else the ground pin of the controller board. It stands in the Logic row of parts; it can be turned, not flipped.
- Junction dots: a thick dot where three or more ends (wire pieces, pins) meet.
- K-9 is closed with this: terminals (ground), junction, turn, flip, probe, play / pause, tips. Named supply marks other than ground were not made.
- Next of the ten, in this order: K-12 (swipe to the two pages), rest of K-8 (scope, sensors, lessons, share), K-10 in four steps (board outline and footprints, auto-route, manual route and layers, SVG and rule check), K-11 (Gerber and drill).
- The gate, controller and ground paths of the solver were not run through the Python mirror. Not compiled, not tested on a phone. No build since v0.1.285 has been reported back by the owner.
- Version 0.1.292 (versionCode 437).

## Earlier
- v0.1.291: K-6 logic gates (NOT, AND, OR, NAND, NOR, XOR) and controller board with step program and code.
- v0.1.290: Tools panel (K-7), "why?", Probe, Flip, Pause.
- v0.1.289: Undo, zoom and Pan, wires follow a turn.
- v0.1.288.2: "Menu" word removed from the Expand Scientific row; only the two words over the answer box open the new pages.
- v0.1.288: Electronics board, first step. v0.1.287: Electrical page. v0.1.286: Expand swipe, Convert keys, page words.

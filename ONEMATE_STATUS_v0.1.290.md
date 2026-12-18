# OneMate STATUS v0.1.290 (2026-12-19)
On top of v0.1.289: K-7 and the parts of K-8 and K-9 that stand on the present board (`ui/ElectronicsBoard.kt`, `engine/CircuitSolver.kt`). Two zips (Full and Lite), which differ only in `gradle.properties`.

- K-7 Tools panel ("Tools" button on the board): 15 tiles read from the catalog (EL1 colour code, EL2 SMD resistor, EL3 capacitor code, EL9 E-series, EL8 LED resistor, EL7 divider, EL5 Ohm, EL6 R C L combinations, EL16 battery, EL14 LM317 and 78xx, EL31 resistor watt and fuse, EL30 heatsink, EL33 trace width, EL12 555, EL48 logic and K-map) and a button to the whole list. `ElectronicsBoardScreen` has a new parameter `onTool` (one call site, `ui/CalcScreen.kt`).
- K-8 part: "why?" on the line of readings of the picked part shows the rule behind its numbers with the numbers of this board (Ohm's law, LED and its series resistor, rated-value resistance, battery inner drop, switch, capacitor charge and energy, inductor energy).
- K-9 part: Probe tool (tap a point: its voltage against the minus of the first battery; `BoardState.nodeVolts`, `nodeGroup`, `voltsAt`), Flip (the two pins change places), Pause / Play of the moving picture. The tool row can be moved sideways.
- Still open of K-8: scope, sensors, damage animation, lessons, share. Still open of K-9: terminals (ground, supply names), junction marks, mirror of multi-pin parts. They need new kinds of parts or time steps.
- Not started: K-6 (ICs, gates, controller board), K-10 (PCB), K-11 (Gerber), K-12 (swipe). The owner asked for "next 10 times" on 19 December; these were held back on purpose because no build since v0.1.285 has been compiled or reported back, and they are large pieces that stand on this board code.
- Rule kept: the two words over the answer box open the new pages; the home menu and the field tiles open the lists.
- Checked: bracket balance of the three changed files, the call site of `ElectronicsBoardScreen`. Not compiled, not tested on a phone.
- Version 0.1.290 (versionCode 435).

## Earlier
- v0.1.289: Undo (60 steps), zoom 1x / 1.5x / 2x with Pan, wires follow a turn.
- v0.1.288.2: "Menu" word removed from the Expand Scientific row; field tiles open the lists.
- v0.1.288: Electronics board, first step (9 parts, drag and drop, wires, cut, values, live steady DC state, tips).
- v0.1.287: Electrical page (live circuit, house load, tiles).
- v0.1.286: Expand swipe, Convert key colours and corners, page words above the answer box.

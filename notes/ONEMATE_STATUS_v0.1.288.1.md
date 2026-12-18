# OneMate STATUS v0.1.288.1 (2026-12-19)
Fix on top of v0.1.288: the Electrical and Electronics tiles of the Convert field tiles (`ConvUi.openMode` in `ui/CalcScreen.kt`) open the new pages (`elechome`, `elcnboard`) too. Every entry named Electrical or Electronics on the calculator screen now leads to the new pages; the older lists are reached only by the button inside each new page and by the Modes sheet. Version 0.1.288.1 (versionCode 432). Not compiled, not tested on a phone.

## From v0.1.288
K-5, first step: the Electronics board, on top of v0.1.287. Delivered as two zips (Full and Lite), which differ only in `gradle.properties`.

- New `engine/CircuitSolver.kt`: `BoardKind`, `BoardPart`, `BoardWire`, `CircuitSolver.solve`. Steady DC by nodal analysis for any wiring (no ready-made cases). Battery = volts with 0.1 ohm inside; lamp, fan motor, buzzer = resistance from their rated values; LED = knee + 8 ohm slope, set so it drops its forward voltage at its rated current; wire, closed switch, inductor = 0.001 ohm; open switch, capacitor, dark LED = 1 gigaohm leak.
- The method was checked with a Python mirror (`tools/solver_check.py`, not in the zip): series loop 9 V + 470 ohm + LED = 14.98 mA (hand value 14.976), two resistors in parallel, open switch, LED the wrong way, short, capacitor, two LEDs without resistor.
- New `ui/ElectronicsBoard.kt` (`ElectronicsBoardScreen`), tool key `elcnboard`, routed in `ui/CalcScreen.kt`. The page word "Electronics" now opens the board; the list of electronics calculators is behind a button on the board.
- Parts (9): battery, resistor, LED, lamp, switch, capacitor, inductor, fan motor, buzzer. A tap puts a part on the board, a drag carries it to a place.
- Tools: Move (drag a part, its wires follow; a tap picks it, a tap on a switch turns it), Wire (drag from point to point), Cut (tap a wire or a part). Turn and Remove for the picked part. Pins on the same point are joined; a wire that ends on a pin or on another wire is joined there; wires that only cross are not.
- Values of the picked part are typed below the board; the board is solved again at once. Shown: volts across, current through, power.
- Drawn live from the solved state: dots along the wires (speed and direction of the current), LED glow, lamp glow, fan turns (direction follows the polarity), buzzer waves, red part on a fault.
- Tips: short circuit, LED above 1.5 x rated current, LED the wrong way, resistor above its watt rating, lamp / fan / buzzer above 1.25 x rated volts, no battery, no current, note on steady DC.
- Board 12 x 11 grid, kept on the phone (SharedPreferences `elcn_board`); Sample and Clear buttons.
- Limits, said in the help text: steady DC only (no charging curve, no AC), simple models. Not in this build: ICs, gates, controller board (K-6), daily tools (K-7), meter / scope (K-8), terminals, mirror, probes (K-9), PCB (K-10), Gerber (K-11), swipe (K-12), undo, zoom.
- Play Store work is parked by the owner (PS-6, PS-8 to PS-11).
- Two versions: Full = `onemate.measure=true`, `onemate.draw=true`; Lite = both false. `onemate.fonts=false` in both. The GitHub repo keeps the Full switches.
- Checked: bracket balance of the two new files and `CalcScreen.kt`, no name clash. Not compiled, not tested on a phone.

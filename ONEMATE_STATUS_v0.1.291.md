# OneMate STATUS v0.1.291 (2026-12-19)
K-6 on top of v0.1.290: logic gates and a controller board on the Electronics board. Two zips (Full and Lite), which differ only in `gradle.properties`. On 19 December the owner gave leave for ten builds in a row, one finished before the next starts; this is the first of them.

- `engine/CircuitSolver.kt`: new kinds NOT, AND, OR, NAND, NOR, XOR (`gate` = number of inputs) and CONTROLLER. `BoardPart.pins` gives all pins (two-pin parts: A, B; two-input gates: in A, in B, out; controller: 5 V, GND, D1 to D4); `BoardPart.program`; `BoardKind.block`, `spanX`, `spanY`.
- Gates work from the first battery of the board (its minus is their zero), else from the 5 V of the first controller board. An input is 1 above half of that supply; an input joined to nothing is 0. An output gives the supply voltage through 50 ohm. Gates and LEDs are settled together (up to 40 rounds); `BoardState.unstable` when they do not come to rest.
- Controller board: its own 5 V (0.2 ohm inside), four output pins that give 5 V or 0 V through 25 ohm. `BoardProgram`: steps "1000:300;0100:300" (pins D1 to D4, milliseconds), run again and again; `code()` writes the same program as a sketch for an Uno-type board (pins 2 to 5). `solve(parts, wires, pinHigh)`; `BoardState.pinAmps`.
- `ui/ElectronicsBoard.kt`: the last box of the row of parts turns it to the logic parts and back; blocks are drawn by `drawBlock` (pins green when high); hit test, move with tied wires, free place and cut work with any number of pins; blocks are not turned or flipped. Picking the controller board shows `McuEditor`: a row per step (four pin boxes, time, remove), "+ Step" (16 at most), "Code" and "Copy".
- Tips: gates without supply, gates that do not come to rest, controller pin above 40 mA. "why?" texts for gates and the controller. Probe reads against the ground pin of the controller when there is no battery.
- Board file: a part line may have a ninth field (the program); older boards load as before.
- Not done of K-6: other ICs (555, counters, flip-flops), truth table to gate circuit (the Logic and K-map calculator is in the Tools panel), the owner's own code or HEX (dropped earlier).
- The new solver paths (gates, controller) were NOT run through the Python mirror; the analog paths were (v0.1.288).
- Checked: bracket balance, no double imports, every use of `.bx` / `.by` on parts read again. Not compiled, not tested on a phone.
- Version 0.1.291 (versionCode 436).

## Earlier
- v0.1.290: Tools panel (K-7), "why?", Probe, Flip, Pause.
- v0.1.289: Undo (60 steps), zoom 1x / 1.5x / 2x with Pan, wires follow a turn.
- v0.1.288.2: "Menu" word removed from the Expand Scientific row; only the two words over the answer box open the new pages.
- v0.1.288: Electronics board, first step. v0.1.287: Electrical page. v0.1.286: Expand swipe, Convert keys, page words.

# OneMate STATUS v0.1.307 (2026-12-19)
On top of v0.1.306: K-6.1 first part, the truth table to circuit maker on the Electronics board.

- New `engine/TruthCircuit.kt`: for 2 or 3 inputs and one output, the table is reduced to the smallest sum of products (fewest terms, then fewest letters) and laid out as parts: battery, one switch per input, NOT gates for the letters that need them, AND gates for the terms, OR gates for the sum, a resistor and an LED.
- New part `NETTAG` ("Net tag", `engine/CircuitSolver.kt`): one pin; all tags with the same number are one point (works like a wire; the solver joins them with a tiny resistance). Not in the parts row; only the generator uses it.
- UI (`ui/ElectronicsBoard.kt`): "Truth table" button next to Examples opens a panel: 2 or 3 inputs, tap the output of each row (1/0), the expression (for example F = A·B' + C) and the gate count are shown, "Make circuit" replaces the board (Undo brings it back) and moves the view to it.
- Checked with a Python copy of the layout (`tools/truth_ref.py`): all 2088 input rows of every 2 and 3 input function (all 254 non-constant functions) give the right output, and no two parts share a pin by accident. The Kotlin was written from that copy; not compiled, not run on a phone.
- Not done (planned v0.1.308): 555 clock and D flip-flop (counter). 4 inputs are not offered.
- Version 0.1.307 (versionCode 456). Two zips (Full and Lite), different only in `gradle.properties`.

## v0.1.307 (2026-12-19)
- Done: K-6.1 part 1: truth table to circuit (2 and 3 inputs), net tags.

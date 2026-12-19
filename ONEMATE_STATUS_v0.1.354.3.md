# OneMate STATUS v0.1.354.3 (2026-12-19)
Fix of v0.1.354.2: the number keypad now closes on every tap that does not touch a number box, also when the tap lands on a button, a card head or any other clickable. Only a tap on a number box keeps (or opens) the keypad.
- `MainActivity.kt`: the root watches every touch before and after the children (without taking it). A tap (no move, one finger) that did not touch a number box clears the focus and calls `KeypadGuard.closeAll()`; the button under the finger still does its own work. A drag or scroll leaves the keypad open.
- `ui/NumberPad.kt`: `KeypadGuard.stamp/touched()`; `numberPadFocus` notes every touch on a number box. `ui/CircuitLabPanel.kt`: choosing a Lab box notes a touch (`LabEdit.key` setter). `ui/GenericToolScreen.kt`: opening the page keypad notes a touch (two places).
- The per-page handlers of v0.1.354.1 and the closers of v0.1.354.2 stay.
- Not covered: taps on drawing canvases that take every touch (board, PCB) are still not counted as "outside" unless the root sees them; the root sees all touches, so these close the keypad too except while they move (drag).
- Tested: bracket balance 0/0 only. Not compiled, not tested on a phone.
- Version 0.1.354.3 (versionCode 516).

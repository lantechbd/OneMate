# OneMate STATUS v0.1.354.2 (2026-12-19)
Fix: a tap on an empty place anywhere in the app closes the open number keypad (all pages, not only Electrical and Electronics).
- `MainActivity.kt`: one tap handler on the root of the app (sees only taps that no button, box or scroll took): clears the focus (closes the focus-based keypad of every number box, `NumberPadHost`) and calls `KeypadGuard.closeAll()`.
- `ui/NumberPad.kt`: new `KeypadGuard` (closers of keypads that are not focus-based). `ui/ProSections.kt` (`LabEditPad`) and `ui/GenericToolScreen.kt` (the tools page keypad and Lab keypad) add their closer while open.
- Earlier per-page handlers of v0.1.354.1 stay (harmless).
- Not covered: a tap on the board drawing of Electronics, on the PCB or other drawing canvases that take every touch themselves. Phone-keyboard text boxes also lose focus on such a tap (normal).
- Tested: bracket balance 0/0 only. Not compiled, not tested on a phone.
- Version 0.1.354.2 (versionCode 515).

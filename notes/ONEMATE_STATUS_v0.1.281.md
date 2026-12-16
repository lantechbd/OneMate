# OneMate STATUS v0.1.281 (2026-12-16)
New Expand (full-screen) Scientific keyboard and a close control for the floating Menu row.
- Expand keyboard (`ui/SciFullKeys.kt`, new): one page, 13 rows x 6 columns = 77 function keys, each key with a main function (big label) and a second function (small amber corner label). Colour groups: trig, hyperbolic, powers, logs, counting, constants/variables, angles/complex, statistics, SI letters, functions. The 6th cell of the last row is Backspace (coral); its SHIFT function is M (memory sheet).
- Under it: editing row (right arrow, left arrow, "(", ")", CE, divide) and number pad (AC 6 7 8 9 x / % 2 3 4 5 - / SHIFT 1 0 . = +). SHIFT functions: right arrow = More page (grid icon), left arrow = +/-, brackets = Undo / Redo, CE = mouse.
- SHIFT: one tap locks it, the next tap unlocks it. It is the same switch as the INV word above the result (`SciUi.inv`). Collapsing Expand turns it off.
- All keys are built from the classic key tables of SciKeypad.kt (same actions as before). Basic, Convert and the small Scientific keypad are unchanged; `SciKeypad(full = true)` now shows the new keyboard, the old `sciFullPages` are no longer used by the screen.
- Menu row in Expand: a small amber tab with an up arrow hangs under the row, and a tap anywhere outside the row also closes it (CalcScreen.kt).
- Checked here: bracket balance, label lookup against SciKeypad.kt tables, call sites. NOT compiled, NOT tested on a phone. Risk points: key height (32.5 dp) on small screens, long labels, fit of 17 rows with the top bar and display.
- Version 0.1.281 (versionCode 423).

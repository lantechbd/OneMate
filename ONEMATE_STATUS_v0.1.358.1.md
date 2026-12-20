# OneMate STATUS v0.1.358.1 (2026-12-20)
Error fix: holding a key (1 s or more) started text selection of its label, as if copying text.
- Cause: the whole app sits in one `SelectionContainer` (MainActivity.kt); a held press on a key's text started the selection.
- Fix: `DisableSelection` around the Scientific keypad (small and Expand, `ui/SciKeypad.kt`), the Basic keypad (`ui/CalcKeypad.kt`) and the INV/DEG/RAD/GRAD word row (`ui/SciFull.kt`). Displays and other texts can still be selected.
- Not compiled here, not tested on a phone. Bracket balance 0/0 on the 3 files.
- Version 0.1.358.1 (versionCode 525).

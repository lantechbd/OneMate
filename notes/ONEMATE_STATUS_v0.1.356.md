# OneMate STATUS v0.1.356 (2026-12-20)
Items 78 and 79 (Expand / full-screen Scientific keyboard, `ui/SciFullKeys.kt`):
- 78 colours (sample approved): arrows, ( ), CE = teal; AC = red; % = brown; digits 0-9 and dot = blue; backspace = violet (same as Norm). Operators and = and SHIFT unchanged. Light theme has pastel versions (`kindFill`).
- 79 long press = the second function of that key alone, SHIFT stays off: on the 6-column function keys (sin -> sin⁻¹, π -> e, STO -> Clr ...), on arrows/brackets/CE (More, ±, undo, redo, mouse tool) and on backspace (M, the memory sheet). A key with no second function keeps its old long press (note toast). Side effect: on keys that have a second function the old long-press note/value toast (for example the variable value on A, B) no longer shows; the second function runs instead.
- Tested: bracket balance 0/0. Not compiled, not tested on a phone.
- Version 0.1.356 (versionCode 522).

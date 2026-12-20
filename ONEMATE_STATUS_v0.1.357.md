# OneMate STATUS v0.1.357 (2026-12-20)
Item 80 (Expand keyboard, `ui/SciFullKeys.kt`): hold times.
- Tap (under 1 s): the key's normal function.
- Hold 1 s to 3 s (small buzz at 1 s): the second function of that key alone, SHIFT stays off (function keys, arrows/brackets/CE, backspace -> M).
- Hold 3 s or more (second buzz at 3 s): the note or value of the key, as the old long press showed (Toast: A/B/D... variable value, constant info, statistics note). On function keys only.
- A key with a note but no second function: 1-3 s hold does nothing, 3 s shows the note. Moving the finger more than about twice the touch slop cancels. The action runs when the finger is lifted.
- New private modifier `holdKey` (replaces the 0.4 s long press of v0.1.356 on these keys). Number pad, operators, SHIFT keep their normal tap.
- Tested: bracket balance 0/0. Not compiled, not tested on a phone.
- Version 0.1.357 (versionCode 523).

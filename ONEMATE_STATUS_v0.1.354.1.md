# OneMate STATUS v0.1.354.1 (2026-12-19)
Fix: on the Electrical page and the Electronics board a tap on an empty place of the page now closes the number keypad (the Circuit Lab keypad and the keypad of a number box). Other tool pages already did this.
- `ui/ElectricalHome.kt`: tap handler on the scrolling body; `ui/ElectronicsBoard.kt`: the same on the page body, the Lab edit state is now held by the page and passed to `BoardProCards` (`ui/ProSections.kt`, one call site).
- Not covered: a tap on the board drawing itself (its own touch handling) does not close the keypad.
- Tested: bracket balance 0/0 only. Not compiled, not tested on a phone.
- Version 0.1.354.1 (versionCode 514).

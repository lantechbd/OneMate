# OneMate STATUS v0.1.279.1 (2026-12-14)

## Fix: page-turn animation also for Basic <-> Convert
- Before: the turning-page animation ran only between Basic and Scientific; Basic <-> Convert changed at once through the small pager.
- Now: every change of page (swipe on the number keys, or a tap on the words Basic / Convert / Scientific) is the same turning page, in the animation style chosen in Settings.
- Changed files: ui/PageFlip.kt (FlipUi route 0/1/2, switchKeypad with undo, swipe code), ui/KeyPages.kt (ConvUi.snap, FnGrid scrollToPage when snap, ModeWords taps call FlipUi.turnNow with a route).
- Direction: Basic -> Convert turns like a move to the right, Convert -> Basic like a move to the left.
- If the turn is not finished, the old page comes back (undo).
- Not compiled or tested on a phone here. Brackets and kotlinc syntax check clean.
- Version 0.1.279.1 (versionCode 412). Rest as in 0.1.279 (see notes/ONEMATE_STATUS_v0.1.279.md).

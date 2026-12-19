# OneMate STATUS v0.1.355 (2026-12-19)
Items 74 and 75 (Scientific, Expand / full-screen keyboard):
- 74: INV, DEG, RAD, GRAD, S⇔D, Menu now stand in a row ABOVE the result box (not inside it). `ui/CalcScreen.kt`: `cardGap` in full screen 6 -> 28 dp, the bar's top padding 3.5 -> 0 dp.
- 75: all 17 key rows of the full keyboard are about 10 % shorter (`ui/SciFullKeys.kt`: key 32.5 -> 29.3 dp, gap 4.5 -> 4.2 dp). They give back one key height (37 dp) plus the 22 dp the word row now takes, so the result box is one key height taller than in 0.1.354.5. No key removed; widths, colours, labels unchanged.
- Check on the phone: key labels and corner letters fit in the shorter keys; the save disk and expand/collapse icon in the box look right.
- Tested: bracket balance not needed (constant and padding edits). Not compiled, not tested on a phone.
- Version 0.1.355 (versionCode 519).

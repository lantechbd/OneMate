# ONEMATE STATUS v0.1.210 (10 Dec 2026)
versionCode 329 / "0.1.210". Built on v0.1.209. Not compiled here; not tested on phone.

## Basic calculator (final sample basic_rrect_3x4_reorder.png)
- The two pill rows of editing keys are now 12 small rounded keys, 3 rows x 4 (CalcKeypad.kt, new FnGrid): grid, undo, redo, mouse / +- ( ) % / AC M CE backspace. Each key 54 dp high, 15 dp corners, 8 dp side gap, 9 dp row gap; fill = KeyStyles.pillFill. Other key styles (keyboard 1 / bar styles) keep their pill rows.
- Number keys a little smaller: LocalKeyBoost 1.12 -> 1.02 (BASIC_KEY_BOOST), labels the same factor.
- The result box keeps its place and height (the keypad is as high as before, so nothing moves).
- Colours unchanged (grey box, matte black keys).

## Scientific (normal and full screen)
- Corners (dp): result box 12 (Scientific only), key panel 12, function tiles 8, number/operator keys 8, the two editing rows 8 (outer corners).
- Full screen: INV/DEG/RAD/GRAD/S-D and Menu sit 8 dp from the left/right edge of the box and ~8 dp from the top (bar padding 0/0/3.5 dp); Menu stays at the right.
- Full screen: big number 8 dp lower (bottom padding 8 -> 0.5 dp) and ~8 dp from the right edge (content padding 14 -> 0, number end padding 8 -> 6 dp), in line with Menu.
- Full screen: the collapse arrow's left edge is in line with INV and the key tiles; its stroke 1.9 -> 1.4.
- Dropped after trying samples: white box, solid black keys, sharp corners.

## Still open
Phone check of 0.1.208 (floating words, 4/5-width keyboard switch, page swipe 48 dp) and 0.1.208.1; Expand button design; more-button in full screen; Basic small keys fillet vs Scientific (asked, not answered).

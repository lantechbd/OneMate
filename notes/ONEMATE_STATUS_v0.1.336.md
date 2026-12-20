# OneMate STATUS v0.1.336 (2026-12-19)
Item 52 groups 2, 3, 4: how-to videos (`ui/HowTo.kt`, `ui/HowToMore.kt`) get the fill-only look.
- Shared drawing parts changed, so every video that uses them follows: `field`, `pill`, `screen`, the table cells (105), the list rows (102) and the calibration card (3) lose their outlines and are filled boxes; the Measure scene 3 inner box is a soft fill.
- Number keypad (`keypad()` helper) added to "type and see" (scene 100) and "convert" (scene 103), keys light up while typing; both scenes re-laid out to make room.
- Kept on purpose: rings, pins, selection marks, ripple, phone outline and outlines of real objects (ruler, card, A4); colours already follow the app theme.
- Not changed: the words and steps of any how-to, other scenes were not redrawn one by one.
- Not compiled, not tested on a phone. Bracket balance checked 0/0.
- Version 0.1.336 (versionCode 494).

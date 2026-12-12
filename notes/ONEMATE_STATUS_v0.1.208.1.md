# ONEMATE STATUS v0.1.208.1 (10 Dec 2026)
Fix (full-screen Scientific, phone screenshot 8:39): the typed line was cut off at the top of the small result box.
- Content of the box starts 34 dp below its top (under the floating INV/DEG/... words).
- Big number scale 0.72 in full screen (LocalBigFontScale).
- Gap above the box 6 dp (was 16 dp); floating words row moved up accordingly.
- History area in full screen: min 30 dp (the typed line), max 64 dp; older lines scroll away above.
Files: ui/CalcScreen.kt, ui/CalcDisplay.kt. Not compiled; not tested on phone.

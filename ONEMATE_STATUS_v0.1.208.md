# ONEMATE STATUS v0.1.208 (10 Dec 2026)

## Changes
- Full-screen Scientific keyboard: INV DEG RAD GRAD S-D and Menu now float over the top of the result box (no own row; smaller, thin text). The result box starts right under the status bar.
- Full-screen: number and operator keys 49 dp -> 40 dp (SciKeypad COMPACT_KEY_H) to give the result box room. The v0.1.206.1 change in Components.kt (it had no effect) is removed.
- Function-key pages: swipe distance back to 48 dp (the 4/5 rule of v0.1.207 was applied to the wrong swipe).
- Basic <-> Scientific keyboard switch (swipe over the number keys): the turn completes only after a drag of 4/5 of the width (PageTurn.COMMIT 0.98, flick ignored); otherwise it returns.
- Basic grey box: the big number is inside the box again (one card); the shrinking box of v0.1.206.2 is removed (splitBox = false).

## Not verified
- Not compiled; not tested on phone. Heights of the key rows and the floating text position in the box are from a picture sample.

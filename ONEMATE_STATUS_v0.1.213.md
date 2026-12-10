# ONEMATE STATUS v0.1.213 (10 Dec 2026)
versionCode 332 / "0.1.213". Built on v0.1.212. Not compiled here; not tested on phone.

- Basic <-> Scientific keyboard switch (ui/PageFlip.kt, pageFlip()): the finger must rest on the number keys for 350 ms (FLIP_HOLD_MS) without moving more than 12 dp; a short tick (LONG_PRESS haptic) tells that the switch is armed; only then a sideways drag (28 dp to start, 4/5 of the width to finish, as before) turns the page. A quick drag, or a drag that starts before the hold is over, only presses/slides over keys and never switches.
- Function-key page swipe in the Scientific panel is unchanged (48 dp).
- Everything else as v0.1.212.

## Still open
Phone check of v0.1.210-213 (hold time may need tuning: 350 ms); the save icon on the collapse arrow in the full-screen box; Expand button design.

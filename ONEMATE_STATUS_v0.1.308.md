# OneMate STATUS v0.1.308 (2026-12-19)
On top of v0.1.307.1: the Electronics board zooms out to the whole board and in to 4x.

- `ui/ElectronicsBoard.kt`: two-finger pinch now works from 0.2x (the whole 60 by 55 board in the window, everything small, as seen from far) to 4x. The point between the fingers stays where it is. Lines are 1.6 dp x zoom (0.45 to 2.2), so they get thinner from far and thicker when near.
- Not compiled, not tested on a phone. Part symbols, dots and text sizes follow the cell size already; text is not scaled separately.
- The 555 clock and flip-flop part moves to v0.1.309.
- Version 0.1.308 (versionCode 458). Two zips (Full and Lite).

## v0.1.308 (2026-12-19)
- Done: board zoom-out/in 0.2x to 4x, line thickness follows zoom.

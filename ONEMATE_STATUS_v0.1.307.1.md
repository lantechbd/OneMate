# OneMate STATUS v0.1.307.1 (2026-12-19)
Fix on top of v0.1.307: on the Electronics board two fingers zoomed the whole page.

- `ui/ElectronicsBoard.kt`: the board canvas now has `.ownsPinch()`, so the app-wide zoom leaves it alone. Two fingers on the board now pinch-zoom the board itself (1x to 3x, the point between the fingers stays in place) and move it, as before. The gesture block no longer restarts when the zoom changes (key is `tool` only).
- Not compiled, not tested on a phone. The x button still cycles 1, 1.5, 2.
- Version 0.1.307.1 (versionCode 457). Two zips (Full and Lite).

## v0.1.307.1 (2026-12-19)
- Done: board pinch zoom and pan kept away from the page zoom.

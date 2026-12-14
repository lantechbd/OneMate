# OneMate STATUS v0.1.279.4 (2026-12-14)
## 1. Zoomed page: one-finger move (ui/AppZoom.kt)
- Before: after zooming, only the page's own up/down scroll worked; sideways and the bottom end (graph, Share/Copy buttons) could not be reached.
- Now:
  - Vertical drag: the zoomed picture moves first to its edge (NestedScrollConnection onPreScroll), then the page content scrolls.
  - Sideways drag, or any drag on a page without scroll: one finger moves the zoomed picture (Final pointer pass, only when nobody else used the move, after a touch slop). Taps are not affected.
## 2. Page-turn only over the drag zone (ui/PageFlip.kt)
- Before: the picture of the old keypad covered the whole keypad block (function keys too).
- Now: only the number-key block (the place with `flipZone()`: Basic number keys, Scientific NumberRows, Convert keys) turns, with the height of that block. Everything outside changes at once.
- `FlipUi.zone` (current place, set by flipZone), `FlipUi.oldZone` (taken when the turn starts). The overlay crops the picture to that rectangle, left/top/right/bottom, all effect styles included.
- Not compiled or tested on a phone here. Brackets and kotlinc syntax check clean.
- Version 0.1.279.4 (versionCode 415). Rest as in 0.1.279.3.

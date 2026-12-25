# OneMate STATUS v0.1.413.1 (2026-12-25) — error fix
Everything in `notes/ONEMATE_STATUS_v0.1.413.md` (and the earlier notes) still stands.

## Fixed
- **Mouse wheel stopped after a short scroll** (owner): the wheel moved the page with a pretend finger; when a slider, a graph, a Circuit Lab block or anything else that takes drags came under the pointer, it took the finger and the scroll stopped. Now, over a page that scrolls, the wheel moves the page itself (`WheelScroller`, `MouseUi.scrollers`, `wheelScroller(st)` in `ChromePage.kt`; `MousePad.kt` `wheelBy`), so it runs from the top to the bottom. Pages using `exportScrollBody` (Electrical, Electronics, CNC, Convert) and `chromeScroll` / `chromeBody` (the tool pages) have it. Shift + wheel (sideways), Ctrl + wheel (zoom) and the special wheel places (graphs, key pages) work as before. Screens with their own plain scroll keep the old way.
- Version 0.1.413.1 (versionCode 593).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

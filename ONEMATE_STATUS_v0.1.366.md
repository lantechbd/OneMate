# OneMate STATUS v0.1.366 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.365.md` still stands.

## What changed
- **The OneMate menu row (name, menu grid, Khata, camera, auto-rotate, crop, history, photo) now stands on every page.** Checked in code: Basic, Scientific, Convert and the tool pages (Electrical, Electronics, CNC, camera, History, Khata, Account) already had it; only the **expanded Scientific keyboard (portrait)** hid it (it showed only after Menu was pressed). Now `TopRow` is drawn there too (`CalcScreen.kt`). The display above the Expand keys gets that much less height.
- **Zoom and scroll**: the row is not part of the zoomed page. `TopRow` uses `fixedInZoom()` (`AppZoom.kt`), so when the whole app is zoomed (two fingers) the row stays at its own place and size; it is outside every scrolling list, so it does not scroll away. Unchanged code, now also in Expand.
- Kept as they were: the small amber three-dot menu button in the Expand bar (0.1.364); the floating row opened by it is still in the code. The full-screen Electronics board and full-screen camera still hide the row on purpose (their own way back).
- Version 0.1.366 (versionCode 536). `google-services.json` inside both zips, not in GitHub.

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools: Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header on Basic, Scientific, Convert, Expand: all builds (`Features.pageWordsRow = false`, v0.1.365).

## Not done / to check
- Not compiled, not tested on a phone. Check Expand: row on top, bar and keys still fit, pinch zoom keeps the row still.
- Open: SHIFT, Norm, backspace and `=` in one blue (E11 shown, not built); Scientific and Expand keys round or square; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

# OneMate STATUS v0.1.365 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.364.1.md` still stands.

## What changed
- **The page-word row under the header is switched off** on Basic, Scientific and Convert (Expand has no such row): Basic, Scientific, Convert, Electrical, Electronics, CNC are gone from there. The pages are reached with the four-squares key and the menu. It is not deleted: `Features.pageWordsRow` (in `ui/Features.kt`) is `false`; set it to `true` to bring the row back. The empty 30 dp stays, so the display and the Convert 0 keep their place. The row on the Electrical, Electronics and CNC pages (`PageWords`) is untouched.
- Version 0.1.365 (versionCode 535). `google-services.json` inside both zips, not in GitHub.

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools (camera, walk, photo, tilt): Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header on Basic, Scientific, Convert, Expand: all builds (`Features.pageWordsRow = false`, v0.1.365).

## Not done / to check
- Not compiled, not tested on a phone. Check the three pages: no word row, nothing moved.
- Open: SHIFT, Norm, backspace and `=` in one blue (sample E11 shown, not built); Scientific and Expand keys round or square; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

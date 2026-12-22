# OneMate STATUS v0.1.367 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.366.md` still stands.

## What changed (simple light look only)
- **The big number (the 0) is now the same on Basic, Scientific, Expand and Convert**: font size 44 sp, line height 50 sp, normal weight, the system font (Roboto on Android; it was the mono font, Medium, about 33 sp on Basic), letter spacing 0, colour #22252B, and it stands 28 dp above the bottom edge of the display (4 dp + 24 dp added in `DisplayArea`; the Convert 0 stands 28 dp above it too). Done in `BigResult` (`CalcDisplay.kt`) through `whiteBig`. A long number steps down to 0.857 of the size, then shrinks, then scrolls, as before. The "Result text size" setting still multiplies it. The sideways screens (half size) are not changed. Dark theme, skins and Keyboard 1 keep their own font.
- Convert's 0 is unchanged (44 sp, line 50 sp, normal, system font).
- Version 0.1.367 (versionCode 537). `google-services.json` inside both zips, not in GitHub.

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools: Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header on Basic, Scientific, Convert, Expand: all builds (`Features.pageWordsRow = false`, v0.1.365).

## Not done / to check
- Not compiled, not tested on a phone. Check the 0 on the four pages: same height and shape; Expand has less display height now (menu row on top and a bigger number).
- Open: SHIFT, Norm, backspace and `=` in one blue (E11 shown, not built); Scientific and Expand keys round or square; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

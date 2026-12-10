# ONEMATE STATUS v0.1.216 (versionCode 335)
Date: 10 Dec 2026. Base: v0.1.215.

## Changed
- Result box (Basic and Scientific, grey look): fill removed, now a hairline outline (0.5 dp) in the old fill colour (dark #1E1E1E / light #E9EAEE). Corners 12 dp in both modes (as in the approved sample).
- Files: ui/BarStyles.kt (cardModifier GREY, border import), ui/CalcDisplay.kt (Scientific GREY branch).

## Not done / notes
- Compose not compiled here (bracket check only; CalcDisplay.kt paren balance equals v0.1.215). Phone test of 210-216 pending.
- Hairline in the dark colour is faint on matte black; if too faint, raise width to 1 dp or lighten the colour.
- Other card looks (LINE, SOFT, ...) unchanged.

## Open
- Save icon overlaps collapse arrow in full-screen box; Expand button design; final pages; Play Store steps.

# ONEMATE STATUS v0.1.221 (versionCode 342)
Date: 11 Dec 2026. Base: v0.1.220.2. Built after the user's explicit order.

## Changed
1. Scientific strip (normal keyboard), ui/SciKeypad.kt: DEG|RAD|GRAD, INV, S-D and Expand are boxes again, without outlines, fill #2C2C2C (light theme: SurfaceHigh). Row weights 3.3 / 0.92 / 1.02 / 0.76 (were 2.9 / 0.95 / 1.1 / 0.62) and 3 dp extra gap before Expand, so Expand is wider, stands apart and is farther from the edge dot.
2. Full-screen Scientific only: keys a little lower (function keys 37.75 -> 35.75 dp, number keys 40 -> 38 dp, the two editing rows 39 -> 37 dp); the result box gets about 28 dp. Normal Scientific and Basic unchanged.
3. Full-screen: with the taller box the newest history line sits below the INV...Menu words; no padding in the box; older lines scroll up under the floating words to the top edge (no code change needed beyond item 2).
4. Full-screen: the save disk of the big number moved from the left corner (it was on the collapse arrow) to just above the second digit from the right (ui/CalcDisplay.kt, offset x -15 dp, y -14 dp from the top-right of the number). Normal mode: unchanged (top-left).
- Basic small keys: kept as they are (pill / circle / one-box samples rejected).

## Not done / notes
- Compose not compiled (bracket counts equal v0.1.220.2). Positions of the disk (offsets) and box sizes are estimates; adjust after a phone screenshot.
- PIN: no code/build/zip without "ফাইনাল" or an explicit build order (claude/ONEMATE_PIN_NO_BUILD_WITHOUT_FINAL.md).

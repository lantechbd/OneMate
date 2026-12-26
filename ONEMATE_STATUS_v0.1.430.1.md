# OneMate STATUS v0.1.430.1 (2026-12-26) — fix: sideways left-hand Scientific backspace
Everything in `notes/ONEMATE_STATUS_v0.1.430.md` (Khata plan: step 2 = v0.1.431, step 3 = v0.1.432) still stands.

## Fixed
- Sideways Scientific, left-hand side (keys on the left): the backspace key pointed right. In the light look it now points left, the same as on the right-hand side (SciKeypad.kt, `mirrorBack = !panelAtStart && !WhiteLook.on`). Upright layouts and the dark look are unchanged.
- Version 0.1.430.1 (versionCode 618).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

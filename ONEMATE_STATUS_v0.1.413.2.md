# OneMate STATUS v0.1.413.2 (2026-12-25) — error fix
Everything in `notes/ONEMATE_STATUS_v0.1.413.1.md` (and the earlier notes) still stands.

## Fixed
- **Build error** (owner's Android Studio): `ComponentGraphs.kt` "Unresolved reference 'clipPath'" and "'translate'" in the light Source and load diagram (v0.1.412). Both are DrawScope extension functions and cannot be called with the package name in front; they are now imported (`androidx.compose.ui.graphics.drawscope.clipPath`, `...translate`) and called plainly. No other change.
- Version 0.1.413.2 (versionCode 594).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

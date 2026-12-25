# OneMate STATUS v0.1.425.1 (2026-12-26) — Ohm page crash fix
Everything in `notes/ONEMATE_STATUS_v0.1.425.md` (and the earlier notes) still stands.

## Fixed
- Crash on the Ohm's law tool (owner's log, v0.1.424.1, Samsung SM-S948B, Android 17): `ArithmeticException: Math error` from `ToolFmt.fromDouble` via `gnum` in the light schematic formula lines (ComponentGraphs.kt `OhmSchematicLight`), when a value was empty or impossible (NaN / infinity, e.g. resistance 0).
  - `gnum` now shows "—" for NaN or infinity; this covers every graph and schematic that uses it.
- Version 0.1.425.1 (versionCode 611).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

# OneMate STATUS v0.1.414.1 (2026-12-25) — fix to match sample E187
Everything in `notes/ONEMATE_STATUS_v0.1.414.md` (and the earlier notes) still stands.

## Fixed
- **Circuit Lab blocks showed no boxes** (owner, phone vs sample E187): the soft shadow (`whiteSoft`, 3 dp) was too faint for white blocks on the white card. New `whiteLift` in `WhiteLook.kt` (7 dp, a little darker, still no outline) for the nine blocks and the Current / Lamp / Ripple tiles; 4 dp side room so the shadow is not cut.
- The running dot on the wires overlapped the arrow; removed, the arrow alone shows the way, as in E187.
- Version 0.1.414.1 (versionCode 596).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

# OneMate STATUS v0.1.426 (2026-12-26) — top-row home key switched off
Everything in `notes/ONEMATE_STATUS_v0.1.425.1.md` (and the earlier notes) still stands.

## Changed
- H2: the four-squares (home / More) key beside the OneMate name in the top row is switched off in the simple light look: `Features.headerHomeKey = false` (CalcScreen.kt `TopRow`). The name and the white icon pill keep their places. More is still reached with the blue four-squares key of each keyboard. Set the flag to true to bring it back.
- Version 0.1.426 (versionCode 612).

## Switched off (see the top of Features.kt)
- Measure, Draw (Lite build), page-word row, pad strokes, expanded Scientific word row, and now the top-row home key.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

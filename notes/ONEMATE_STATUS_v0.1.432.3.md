# OneMate STATUS v0.1.432.3 (2026-12-27) — fix: one open tile on the More / home page
Everything in `notes/ONEMATE_STATUS_v0.1.432.2.md` and earlier notes still stands. Khata step 2 = v0.1.433, step 3 = v0.1.434.

## Fixed (owner: "Finance opens Finance, Productivity opens Productivity")
- ModeSheet.kt: the page let many tiles stay open together. A tile opened earlier (Productivity) stayed open when Finance was tapped, and the saved state brought both back.
  - Now opening a tile closes the one opened before.
  - A saved state brings back only the last open tile.
- Not changed: a group with a single tool (Finance → "Finance") still shows its panel with that one tile.
- Version 0.1.432.3 (versionCode 623).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

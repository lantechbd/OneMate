# OneMate STATUS v0.1.429 (2026-12-26) — More page M2, history only on "="
Everything in `notes/ONEMATE_STATUS_v0.1.428.md` (and the earlier notes) still stands (Firebase `settings_push` how-to in notes/ONEMATE_STATUS_v0.1.427.md).

## Changed
- M2, More / Home page (simple light look):
  - Mode and tool tiles: white with a soft shadow, icon 24 dp with a bolder line (2.1) in the group colour; an open tile keeps its soft group colour (ModeSheet.kt).
  - Group cards: white with a soft shadow (was #FBFBFC).
  - Search box: white with a soft shadow (was grey #EBEDF0) (CatalogScreen.kt `CatalogSearch`, lightPill).
  - Groups unchanged: Everyday (Basic, Scientific, Khata, Programmer, [Measure in Full], Finance, Converters, Utilities, Productivity), Engineering (Electrical, Electronics, Mechanical, Civil, Engineering, Programming), Science & formulas (Math formulas, Physics formulas, Mathematics, Chemistry), Life & work (Medical, Agriculture, Manual).
- History (owner: "231 +" then AC went into the history):
  - Default: only "=" puts a calculation in the history (`CalcViewModel.saveLive` returns at once).
  - New Settings switch "Keep calculations without =" (`UiSettings.keepLive`, pref `keepLive`, default off; next to Auto-rotate). On: a finished calculation is also kept on AC or on leaving the page; an unfinished one (ending in an operator) or a lone number never is.
  - "Default all" turns the switch off. Old wrong entries stay until deleted by hand.
- Version 0.1.429 (versionCode 616).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

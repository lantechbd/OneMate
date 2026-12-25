# OneMate STATUS v0.1.425 (2026-12-26) — new app icon B2
Everything in `notes/ONEMATE_STATUS_v0.1.424.1.md` (and the earlier notes) still stands.

## Changed
- App icon B2 (sample ICON3): soft blue tile #DCE7FC; four rounded keys: white with dark + − × (#4A4F59) and the = key in Mate blue #2F6FDB with white bars.
  - `drawable/ic_launcher_foreground.xml` rewritten (inside the 66 dp safe zone), `values/ic_launcher_background.xml` = #DCE7FC.
  - `drawable/ic_launcher_monochrome.xml` (themed icons, Android 13+): the signs and the = key solid, the other keys faint.
  - Developer page logo tile (Developer.kt `DevMark`) now soft blue to match.
- Version 0.1.425 (versionCode 610).

## Waiting
- 83 Owner may still ask for a slightly darker tile (#CFDDFB).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

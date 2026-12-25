# OneMate STATUS v0.1.419.1 (2026-12-25) — build errors of v0.1.419 fixed
Everything in `notes/ONEMATE_STATUS_v0.1.419.md` (and the earlier notes) still stands.

## Fixed (owner's build log)
- MouseSettings.kt:93 `padding` unresolved: import added.
- SettingsGroups.kt:174 `background` / `padding` unresolved: imports added.
- ProSections.kt:375 "Argument already passed": "This resistor" already had `startOpen = true`; the second `startOpen` removed.
- ScanScreen.kt:475 `onClick` / Boolean mismatch: the new `lift` parameter of `ScanLightButton` stood after `onClick`, so trailing lambdas and positional calls landed on it. `lift` now stands before `onClick` (default params before the last lambda) and every call names `onClick`.
- Version 0.1.419.1 (versionCode 603).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

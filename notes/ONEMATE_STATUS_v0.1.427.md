# OneMate STATUS v0.1.427 (2026-12-26) — settings pushed from the Firebase console
Everything in `notes/ONEMATE_STATUS_v0.1.426.1.md` (and the earlier notes) still stands.

## Added
- `data/RemoteSettings.kt`: the owner can change settings on every phone from Firebase Remote Config, without an app update.
  - Parameter `settings_push` (String): `key=value;key=value`, e.g. `cdL=1;cdD=1` (standard answer box = no box in the light look).
  - Parameter `settings_push_ver` (Number): the values are applied once on each phone whenever this number is higher than the last one applied there.
  - Works for every phone with v0.1.427 or newer, signed in or not. Read after the Remote Config fetch in `FeatureGate.init` (fetch interval 1 h, so a change reaches a phone within about an hour of opening the app).
  - `UiSettings.applyRemote` (Theme.kt): keys of the settings list go through `apply` (also saved to the account), the phone-only keys (cdL, cdD, basicKeys, sciKeys, barL, barD, homeStyleL, setThemeL, appTheme, ...) through `applyLocal`.
  - Only values are sent, never code: inside the Google Play rule against downloading executable code.
- Not added: syncing the phone-only look settings to the account (Remote Config already reaches every phone).
- Version 0.1.427 (versionCode 614).

## How to push a setting (Firebase console)
1. Firebase console → project → Run → Remote Config.
2. Add parameter `settings_push`, type String, value e.g. `cdL=1;cdD=1`.
3. Add parameter `settings_push_ver`, type Number, value 1 (next push: 2, 3, ...).
4. Publish changes.

## Play Store
- Data safety form: settings are synced to the user's account (already true before this build).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

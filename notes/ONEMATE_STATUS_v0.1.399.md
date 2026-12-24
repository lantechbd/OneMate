# OneMate STATUS v0.1.399 (2026-12-24)
Everything in `notes/ONEMATE_STATUS_v0.1.398.md` (and the earlier notes) still stands.

## What changed
- **App icon white** (sample E151-C): `ic_launcher_background` #FFFFFF; `ic_launcher_foreground.xml`: ring #2F6FDB, right side and third key amber #FFB020, first two keys #C9CDD3. The monochrome (themed) icon is unchanged.
- **Black icon kept in stock, not in use** (the user's wish): `drawable/ic_launcher_foreground_black.xml`, colour `ic_launcher_background_black` #0A0A0A, `mipmap-anydpi-v26/ic_launcher_black.xml` and `ic_launcher_round_black.xml`. To bring it back, point the manifest's `android:icon` / `android:roundIcon` at `@mipmap/ic_launcher_black` / `@mipmap/ic_launcher_round_black` (or copy the black colours back).
- **Inside the app** (`Developer.kt` `DevMark`, used in the About page title bar and header): white tile with a thin E4E6EA edge, same new icon.
- Version 0.1.399 (versionCode 577). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: home screen and app list icon (some launchers keep the old icon until the phone restarts or the launcher cache is cleared), About page icon.
- Open list as in v0.1.397.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

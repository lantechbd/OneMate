# OneMate STATUS v0.1.381.1 (2026-12-22)
Error fix only. Everything in `notes/ONEMATE_STATUS_v0.1.381.md` still stands.

## What was fixed
- Build error in `PageTile.kt` line 30 ("This annotation is not applicable to target 'top level property with backing field'"): the `@Composable` of `PageTile` had ended up above the new `LocalLightTile` value. `LocalLightTile` now stands above the comment of `PageTile`, and `@Composable` is on `PageTile` again.
- The other files changed in v0.1.379 to v0.1.381 were searched for the same mistake (an annotation above a value or a comment); none found.
- Version 0.1.381.1 (versionCode 553). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled here. If the build stops at another line, send the message.
- Waiting for "final": the Ohm / tool page light look (sample E87) with step 2 (Own circuit) always open.

# OneMate STATUS v0.1.378.1 (2026-12-22)
Error fix only. Everything in `notes/ONEMATE_STATUS_v0.1.378.md` still stands.

## What was fixed
- **Khata home page, light look: filter row** (`LightTab` in `Khata.kt`). The blue line under the chosen tab used `fillMaxWidth()`, so the chosen tab (All) took the whole row and Get, Give, Settled and the sort button had no room and were not drawn. The line now uses `matchParentSize()` and keeps the width of its own tab, as in sample E63.
- Version 0.1.378.1 (versionCode 549). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the Khata page: All, Get, Give, Settled with their counts and "Most due" in one row; the blue line only under the chosen tab; the sort menu.

# OneMate STATUS v0.1.382.1 (2026-12-22)
Error fix only. Everything in `notes/ONEMATE_STATUS_v0.1.382.md` still stands.

## What was fixed
- **Search field did not react everywhere** (reported: a tap near the magnifier worked, a tap at the right end or above / below the words did nothing).
  - Cause: on the Settings page the text field was only as tall as one line of text inside a 44 dp bar, so a tap above or below the words landed on the bar, not the field; on the Khata page a tap on the magnifier or the edges landed on the round row, not the field.
  - Fix (`AccountScreen.kt` `AccountSearchBar`, `Khata.kt` light search): the field now fills the full height of the bar, and a tap anywhere on the bar puts the cursor in the field and opens the keyboard (`FocusRequester`). The sliders icon on Settings still opens the Settings looks.
  - The Home (modes) and catalog search (`CatalogSearch`) already take a tap anywhere in their box; unchanged.
- Version 0.1.382.1 (versionCode 555). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check: Settings search and Khata search, tap at the left, the middle, the right end and above / below the words.

# OneMate STATUS v0.1.388 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.387.md` still stands.

## What changed
- **Back-to-top button** (sample E110): History (`Screens.kt` `HistoryFastScroll`) moved from the bottom centre to the bottom right corner; the tool pages (`ToolChrome.kt`) already sat there. In the light look both are the Next key colours: soft blue E3ECFD with a blue arrow (2F6FDB) and a soft shadow. Other looks keep amber.
- **History, light look** (sample E111):
  - No "TODAY" heading; the other day headings (Pinned, Yesterday, dates) stay.
  - The sync state (Synced / Syncing / Sign in to sync) sits at the right end of the date tabs (`HistoryDates.kt` `HistoryLightTabs`, new last parameter `trailing`; its one call site passes `syncChip`).
  - The second search and star icons in the header (drawn by the old code under the light ones) are gone in the light look; the bin icon stays.
- Version 0.1.388 (versionCode 561). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: History header (search, star, menu, bin), the tabs with Synced at the right, no TODAY line, the back-to-top button at the right on History and on a long tool page.
- A long custom date label in the tabs may leave little room for the sync word.
- Open: text boxes that use the phone keyboard; the expression keypad and the Sheet keypad colours (if wanted); the rest of the component-page look; "Net:" in grey and no decimals in the Khata totals (if wanted); light style for the customer page; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks. Parked: the Settings search field.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

# OneMate STATUS v0.1.396 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.395.1.md` (and the v0.1.395 / v0.1.394 notes) still stands.

## What changed (light look, History page)
- **Tabs** (sample E130; `HistoryDates.kt` `HistoryLightTabs`): no "7 days"; the row is All · 15 days · 30 days · Custom, Synced stays at the right end. A 7-day range left from before goes back to All. The dark look keeps its own word row.
- **Fast-scroll bar** (samples E130.1, E131-B; `Screens.kt` `HistoryFastScroll`): a thin grey bar (2.5 dp) right at the screen edge, outside the cards; the list no longer keeps 22 dp free at the right, so the cards are as wide as the tab row. While the list moves (finger on the list or on the bar) the bar turns 6 dp wide and blue 4D8DF7 and floats over the cards without moving them; 0.7 s after the list stops it is thin and grey again. Its touch strip is 14 dp, half of it over the card edge. The dark look keeps the old bar.
- Version 0.1.396 (versionCode 573). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: History tabs, the bar at rest and while scrolling, dragging the bar, the menu dots of the cards still take a tap.
- Open list as in v0.1.394.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

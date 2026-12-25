# OneMate STATUS v0.1.406 (2026-12-25)
Everything in `notes/ONEMATE_STATUS_v0.1.397.md` (and the earlier notes) still stands.

## Base
- 2026-12-25: at the owner's request everything made after v0.1.397 was deleted (code and notes). Work starts again from v0.1.397.
- The numbers 0.1.398 to 0.1.405 are not used again. versionCode 585 is above every build the owner had on his phone, so this one installs over them.

## What changed (light look only; the dark look keeps the old cards)
- **House load, Electrical page** (from the owner's picture, `ElectricalHome.kt`):
  - `HouseSummaryCard`: MAX DEMAND in kW, "of X kW connected · rule", gear button (soft blue circle) that opens the settings, one bar coloured by appliance with a legend, tiles Main current / Main breaker / Units per month / Bill per month.
  - `HouseListCard`: "Appliances · N", "Sample list" link, one row per appliance (coloured icon tile, name, "count × W · h/day", thin bar, total W, chevron), QUICK ADD chips Light, Fan, AC, Fridge, Other (a new row opens its sheet at once).
  - `HouseEditSheet` (bottom sheet): name typed in place, How many / Power / Hours a day with − and + (hold runs on), the number typed with the phone keyboard, TYPE chips, AC SIZE (TON) chips and the AC kind chips, Delete (soft red) and Done (soft blue).
  - The old second card is "House settings" behind the gear (supply V, demand rule, tariff, slabs, other charges, notes); its six stat boxes are hidden in light because the summary card shows them.
  - Same calculations and saved rows as before.
- Version 0.1.406 (versionCode 585). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled here. Check on the phone: House load (gear, list, sheet, quick add, delete).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

# OneMate STATUS v0.1.392 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.391.md` and `notes/ONEMATE_STATUS_v0.1.391.1.md` still stands. See also `ONEMATE_DESIGN_RULES.md` (pinned rules).

## What changed
- **Pinned rule applied app-wide (light look only)**: buttons that were filled amber are now soft blue `AccentFill` (E3ECFD) with blue words and icons `AccentInk` (2F6FDB). New in `WhiteLook.kt`: `AccentFill`, `AccentInk` (dark look, themes and skins keep amber and the old ink).
  - 75 button backgrounds in 40 files, and the words / icons on them (65 places).
  - Left amber on purpose: switches and tick boxes (white thumb or tick would not show on soft blue: Settings switch and radio, mouse settings, Recycle Bin, PCB export, page export, Khata and History tick marks), thin bars and dots (page dots, chart bars, side bars, drag handles, the dark-look side marks), colour swatches, the avatar circle, the theme / home-style / key-lab design pickers, amber tints (alpha) and the classic mode sheet.
- **Zoom badge** (sample E119; `AppZoom.kt`): soft blue, blue word, light soft shadow.
- **Search boxes** (`focusOnTap` in `WhiteLook.kt`): a tap anywhere on the box opens the field and the keyboard: mode page / calculator lists / tool picker (`CatalogSearch`), Settings (`SettingsSearchBox`), History filter (`HistoryFilterBar`). Account and Khata were done in v0.1.382.1.
- **Account picture on the mode page** (sample E118-A; `CalcScreen.kt` `TopRow` part 1): 36 to 31 dp in the light look, at the right edge.
- Version 0.1.392 (versionCode 567). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: a few of the changed buttons (Save / OK buttons of dialogs, chips in Electrical, Khata buttons, Recycle Bin, page export), the zoom badge, the mode page search (tap at the right end), Settings and History search, the account picture.
- Open: text boxes that use the phone keyboard; the expression keypad and the Sheet keypad colours (if wanted); the rest of the component-page look; "Net:" in grey and no decimals in the Khata totals (if wanted); light style for the customer page; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks. Parked: the Settings search field.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

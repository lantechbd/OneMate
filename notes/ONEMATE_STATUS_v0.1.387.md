# OneMate STATUS v0.1.387 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.386.md` still stands.

## What changed
- **Page chooser without title** (sample E106; `ElectricalHome.kt` `PageChooserSheet`): "Choose a page" is gone; the 14 dp padding is now even on all four sides.
- **Value pill of a held key** (sample E108-B; new `InfoPill.kt`):
  - `InfoPill` holds the text; `InfoPillHost()` draws it (white pill, one line, blue copy icon, grey cross; dark grey pill in the dark look), 140 dp above the bottom. It stays until the cross is pressed; copy copies the part after " = ".
  - Shown from the Scientific keypad wrapper (`SciKeypad`), so it works on the small and the expanded keyboard.
  - `pressSciKey` shows constant notes, statistics notes and variable values in the pill (were short system messages).
  - Timing on both keyboards: tap = the key; held 1 s = its second function; held 2 s or more = the value pill. `holdKey` (`SciFullKeys.kt`) is now internal, its long step moved from 3 s to 2 s, and the small keypad (`FnKey` in `SciKeypad.kt`) uses it instead of the system long press.
- **Side page marks of the Scientific keypad** (sample E109-B2; `CalcScreen.kt`): in the light look a thin 6 dp track (ECEEF1) with a moving part in the equals soft blue (E3ECFD). The dots under the keys (above the mouse key) are unchanged.
- Version 0.1.387 (versionCode 560). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: page chooser; mp key tap / 1 s / 2 s on both keyboards, copy and cross; the side track on the small Scientific keypad.
- The side track in E3ECFD is very faint (shown to the owner); the darker blue (B3) is the fallback if wanted.
- Open: text boxes that use the phone keyboard; the expression keypad and the Sheet keypad colours (if wanted); the rest of the component-page look; "Net:" in grey and no decimals in the Khata totals (if wanted); light style for the customer page; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks. Parked: the Settings search field.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

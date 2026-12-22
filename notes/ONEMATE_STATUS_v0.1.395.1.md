# OneMate STATUS v0.1.395.1 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.395.md` still stands.

## What changed (fix)
- **Search boxes did not open on a tap away from the words.** The old way (v0.1.382.1, v0.1.392) put a click handler over or around the text field that asked for focus; on the phone it did not open the keyboard. Now the text field itself is the whole box: icon, hint and clear button are drawn inside the field (new `SearchBoxField.kt`), so a tap anywhere is the field's own tap and Android opens the keyboard.
- Changed: Khata customer search (light), Settings search (`SettingsSearchBox`), Settings page bar with the sliders mark (`AccountSearchBar`), mode page / catalog search (`CatalogSearch`, used on many pages), History search, the unit search of the Convert keys, the Convert page search, and every `KhataInput` box (its inner space is now part of the field).
- Version 0.1.395.1 (versionCode 572). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: tap the empty right end and the magnifier of each search box; the keyboard must open. Also after closing the keyboard with Back, a second tap must open it again.
- Open list as in v0.1.394.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

# OneMate STATUS v0.1.398 (2026-12-24)
Everything in `notes/ONEMATE_STATUS_v0.1.397.md` (and the earlier notes) still stands.

## What changed
- **Page-word row back** (sample E142; `Features.pageWordsRow = true`, `KeyPages.kt` `ModeWords`): over the top left of the result box on Basic, Scientific and Convert, only the three words Basic · Scientific · Convert (Electrical, Electronics and CNC removed from the row; they stay in the four-squares chooser). Not on the Expand keyboard.
- **Open page word** (sample E148-A): light look #3A3F47 (a little less black), semibold; the other two grey 8A8F98; no background.
- **Logo and four squares** (sample E149-A): light look "Mate" and the four-squares key in the lighter blue #4D8DF7 (`WhiteLook.LogoBlue`); the four squares' line 1.6 -> 1.2. The other accents of the calculator pages stay #2F6FDB.
- Version 0.1.398 (versionCode 576). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: the word row on the three pages (tap to switch), its place under the top dashed line, the logo colour and the four squares.
- Open list as in v0.1.397.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

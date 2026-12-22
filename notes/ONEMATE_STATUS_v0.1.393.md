# OneMate STATUS v0.1.393 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.392.md` still stands. The button style is now the one style of the app: see `ONEMATE_DESIGN_RULES.md`, PIN 1 (final, owner 2026-12-22).

## What changed (light look only)
- **Khata New customer** (sample E120; `Khata.kt`): soft blue E3ECFD, blue sign and word 2F6FDB, the light soft shadow of the keys (was pale amber with a heavy shadow).
- **Khata, more**: the note "Choose a customer to add …" soft blue with blue words; Export in the mark mode soft blue with blue words (`SelectAction` ink); the due bar (`KhataExtras.kt` `DueStrip`) soft blue with blue words, deep blue with white words while it is on.
- **Chosen tiles and chips that were amber tints** (16 places; new `accentTint(alpha)`, `accentTintInk(old)` in `WhiteLook.kt`): soft blue, blue words or icon where the old code coloured them amber, and no amber frame: page tiles (`PageTile.kt`), catalog chips, CNC lists, Electronics Examples, Guide, page export, QR, resistor choices, zoom kit, the account button highlight.
- Searched the whole source for other amber fills (solid, pale, tinted, `OpenGold`, `CatGold`, `SoftGold`, `AmberText`): nothing else left in a button of the light look; kept on purpose as listed in the rules file.
- Version 0.1.393 (versionCode 568). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: Khata (New customer, due bar, mark mode Export), a tool page's page tiles, the page export sheet, the CNC page lists, the resistor choices.
- Open: text boxes that use the phone keyboard; the expression keypad and the Sheet keypad colours (if wanted); the rest of the component-page look; "Net:" in grey and no decimals in the Khata totals (if wanted); light style for the customer page; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks. Parked: the Settings search field.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

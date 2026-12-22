# OneMate STATUS v0.1.394 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.393.md` still stands. Button style: `ONEMATE_DESIGN_RULES.md`, PIN 1.

## What changed (light look only)
- **Khata Mark button** (sample E124; `Khata.kt` `HomePageLight`): a soft blue "Mark" pill before the chart icon opens the mark mode (long press still works; "Select" removed from the three-dot menu).
- **Khata mark mode**: the title shows "N marked" with the hint "Tap a customer to mark or unmark", a close mark in place of the back arrow, and a soft blue "Mark all" pill that turns into "Unmark all" when every shown customer is marked. Empty round boxes on the rows (already there) get a tick when marked.
- **Mark-mode buttons**: a white panel at the bottom with three buttons, icon over the word: Statement and Export soft blue with blue words, Delete soft red FDECEA with red D93025 words (new `MarkAction`, `KhataPill`).
- **Page()** (`Screens.kt`): new optional `subtitle` and `close` parameters (defaults keep all other pages the same).
- **Export dialog** (sample E123; `ShareDownloadDialog`): marked format soft blue with a small tick, "Mark all" blue, Download and Share both the pinned soft blue button with the light soft shadow, no border; Share uses the box-with-arrow icon. The dark look is unchanged.
- **Top menu pill** (sample E125; `CalcScreen.kt` `lightPill`): order now History · Khata · Camera · (ruler) · rotate · capture · account.
- Version 0.1.394 (versionCode 569). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: Khata Mark button, mark mode (title, Mark all / Unmark all, close, bottom panel), Export dialog, top pill order.
- Open: text boxes that use the phone keyboard; the expression keypad and the Sheet keypad colours (if wanted); the rest of the component-page look; "Net:" in grey and no decimals in the Khata totals (if wanted); light style for the customer page; switches and tick boxes; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD and 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks. Parked: the Settings search field; "Mate" and the grid key in blue (E121 colour part).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

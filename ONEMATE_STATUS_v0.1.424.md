# OneMate STATUS v0.1.424 (2026-12-26) — compact Khata page (K8 + K9-C)
Everything in `notes/ONEMATE_STATUS_v0.1.423.md` (and the earlier notes) still stands.

## Changed (Khata, simple light look: `HomePageLight` in Khata.kt)
- K8: the title row (back arrow, "Khata", warning, report, help, language, mouse, three dots) is gone; it shows only in mark mode (count, Mark all, close). `Page` got `showHead` (default true, Screens.kt).
- K9-C: no Balance and Customers cards or section heads:
  - One full-width white search box with three icons inside on the right: Report, Mark, Deleted.
  - One row of chips: All (count) · Get (total, green) · Give (total, blue); tap Get/Give again to return to All; sort icon at the right (menu unchanged).
  - Totals and customer amounts in short form (`moneyCompact`): lakh/crore where the lakh style is used, otherwise M/B.
  - Removed from the page: the Net line and the Settled filter (owner chose C); the help, how-to video and language/mouse buttons of the old title row.
- Demo note and due-today strip stay above the search.
- Version 0.1.424 (versionCode 608).

## Waiting
- 75 Left-hand sideways Scientific: backspace stays pointing right unless the owner asks.
- 80 Khata: any of the old three-dot menu items (Help, How to use) to be placed somewhere else?

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

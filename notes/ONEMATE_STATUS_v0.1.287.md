# OneMate STATUS v0.1.287 (2026-12-19)
K-4: the new Electrical page, first version, on top of v0.1.286. Delivered as two zips (Full and Lite), which differ only in `gradle.properties`.

- New file `ui/ElectricalHome.kt` (`ElectricalHomeScreen`), tool key `elechome`, routed in `ui/CalcScreen.kt`. The page word "Electrical" (above the answer box) now opens this page; "Electronics" still opens its list.
- Live circuit card: source, wire, lamp. Voltage by a drag bar (100 to 280 V), load resistance typed (default 40 ohm). I = V / R and P = V x I are shown at once; the dots on the wire run faster with more current, the lamp glows with the power (full at 2 kW). MCB chips 6, 10, 16, 20, 32 A with a bar: green, amber above 80 %, red above the rating.
- House load card: rows of name, number, watts, hours a day (8 sample rows, add / remove / sample list). Rows are kept on the phone (SharedPreferences `elec_home`). A coloured bar per row shows its share.
- "What this house needs" card: supply V (220), demand % (60), connected W, max demand kW, main current, main breaker (same rule as the House load calculator E7: first size of `Electrical.BREAKER_SIZES` at or above 125 % of the current), units a month (watts x hours x 30 / 1000), bill a month when a unit price is typed. No cable size is stated here; the text points to the Cable size calculator.
- Tiles E1, E4, E5, E6, E8, E9, E10, E31, E41 read from the catalog (name, icon, link) and open the calculator; a button opens the list of all electrical calculators. Reference note card at the end.
- Not in this build: swipe to the Electrical page (K-12), Electronics page (K-5 to K-11).
- Differences from the sample picture: one bar colour per row from a fixed list; no currency sign on the bill (the user types the unit price).
- Play Store work is parked by the owner (PS-6, PS-8 to PS-11).
- Two versions: Full = `onemate.measure=true`, `onemate.draw=true`; Lite = both false. `onemate.fonts=false` in both. The GitHub repo keeps the Full switches.
- Checked: bracket balance of the new file and of `CalcScreen.kt`, no name clash of the new private names, signatures of `ToolHeader`, `RefButton`, `SvgIcon`, `label`, `CatalogItem`. Not compiled, not tested on a phone.
- Version 0.1.287 (versionCode 430).

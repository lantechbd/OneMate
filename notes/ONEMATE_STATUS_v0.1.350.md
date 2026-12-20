# OneMate STATUS v0.1.350 (2026-12-19)
Item 67: Bangladesh home rates in the slab bill of the House load card (`ui/ElectricalHome.kt`).
- Button "Bangladesh home rates (BERC 2026)" fills the slabs: 0-75 5.26, 76-200 8.50, 201-300 9.10, 301-400 9.62, 401-600 15.01, above 600 17.35 (Tk per unit), and the lifeline: up to 50 units the whole bill at 4.63. Source: the BERC order of 3 June 2026 (bdnews24, Financial Express, Ittefaq) and its rollback of 4 June 2026 for the lifeline and the first tier (bdnews24, Jugantor). One site lists 9.30 and 10.91 for two tiers; the news reports above agree on 9.10 and 15.01, which are used.
- New lifeline row (limit and price, blank = none): if the units stay at or below the limit the whole bill is units x lifeline price; above it all units go through the slabs from the first one. Saved with the tariff.
- Check with the BD rates (kotlinc): 100 units = 607.0 Tk, 494 units = 4739.94 Tk, 700 units = 8066.0 Tk. Energy charge only: demand charge, meter rent and 5 % VAT are not added (calculator sites list 42 Tk per kW demand charge and 5 % VAT; not verified from an official page).
- Tested here: SlabBill by kotlinc, bracket balance 0/0 for the UI. UI not compiled, not tested on a phone.
- Version 0.1.350 (versionCode 509).

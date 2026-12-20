# OneMate STATUS v0.1.351 (2026-12-19)
Item 68: the Bangladesh home rates are the starting tariff of the House load card (`ui/ElectricalHome.kt`).
- Until the person saves a tariff of their own, "By slabs" is on with the BERC home rates (0-75 5.26, 76-200 8.50, 201-300 9.10, 301-400 9.62, 401-600 15.01, above 600 17.35) and the lifeline (up to 50 units at 4.63). Every number can be changed, slabs can be added or removed, "One price" is one tap away, and the button "Bangladesh home rates (BERC 2026)" brings the starting rates back.
- A tariff saved by an earlier build (v0.1.349 or v0.1.350) is kept as it is.
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.351 (versionCode 510).

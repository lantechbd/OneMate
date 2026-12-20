# OneMate STATUS v0.1.348 (2026-12-19)
Item 65: an air conditioner by tons on the House load card (`ui/ElectricalHome.kt`).
- A row whose type is "AC/heater" shows a Ton line (0.75, 1, 1.5, 2, 2.5, 3, 4): a tap sets the W of the row to ton x watts per ton. A second line picks the kind: Old / window 1500 W per ton (the 1500 W of a 12000 BTU/h window unit in BNBC Table 8.1.16), Normal split 1200 W, Inverter 900 W. Changing the kind moves the rows that sit exactly on a ton to the new watts. The 1200 and 900 W figures are typical estimates (about EER 10 and 13), written as such on the card; the nameplate power is better and can be typed in the W box.
- The type chips of each row are now always shown (before: only for the USA and Australia rules), so any row can be marked as an AC.
- The count box of the row gives the number of ACs.
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.348 (versionCode 507).

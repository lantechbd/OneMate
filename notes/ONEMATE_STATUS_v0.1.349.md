# OneMate STATUS v0.1.349 (2026-12-19)
Item 66: the bill by slabs on the House load card (`ui/ElectricalHome.kt`, new `engine/SlabBill.kt`).
- Two buttons "One price" / "By slabs". By slabs: rows of "last unit of the slab" and "price"; the first slab runs from 0, each next one from the limit before it, the last row has no limit ("Above x"). "+ Add a slab" adds a row before the last, with a limit 100 units above the one before; a row can be removed (two rows stay). Under each row with units in it: units x price = amount. BILL / MONTH shows the sum of the slabs on the monthly units of the card.
- The tariff (on/off and the rows) is kept on the phone between visits.
- Rule: each block of units is charged at the price of its own slab. A limit written as "last unit" means the first slab 0 to 100 holds 100 units (a tariff written 0-99, 100-199 is entered as 100, 200). This is the energy charge only: demand charge, VAT and fixed charges are not added.
- Tested here: SlabBill by kotlinc (494 units, limits 100 and 200, prices 5, 7, 10 gives 4140; 80 units gives 400; an out-of-order limit gives an empty slab); bracket balance 0/0 for the UI. UI not compiled, not tested on a phone.
- The Running cost card of the sections below still has one price only.
- Version 0.1.349 (versionCode 508).

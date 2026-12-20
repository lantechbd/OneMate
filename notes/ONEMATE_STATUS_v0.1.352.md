# OneMate STATUS v0.1.352 (2026-12-19)
Item 69: other charges in the House load bill (`ui/ElectricalHome.kt`).
- New boxes under the tariff, all blank = 0 and saved: demand charge per kW (times the house demand in kW shown by the card), fixed charge per month, VAT %.
- Bill = (energy + demand + fixed) x (1 + VAT/100); works with "One price" and "By slabs". A breakdown line shows when any extra is above zero. With all three at zero the bill is unchanged.
- No rates are filled in: the demand charge and VAT of Bangladesh were not verified from an official page.
- Tested: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.352 (versionCode 511).

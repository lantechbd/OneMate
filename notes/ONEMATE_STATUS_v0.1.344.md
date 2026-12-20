# OneMate STATUS v0.1.344 (2026-12-19)
Item 59: Circuit Lab on both pages, and the load on every part of the Electronics board.
- Electrical (`ui/ElectricalHome.kt`): a folded "Circuit Lab" card under Live circuit (the Ohm page `LabPanel`, all blocks typed; its mains block takes the volts of the live circuit).
- Electronics (`ui/ProSections.kt`): the same folded Circuit Lab; and a new open card "Load on every part" (`BoardStressCard`): every part against its limit as a bar and a percent, biggest first, green up to 70 %, amber to 100 %, red above. Resistor W, LED mA, lamp/motor/buzzer/speaker V, fuse A (not when blown), diode 1 A, small transistor 100 mA, controller pin 40 mA (the last three are common data-sheet values, said on the card).
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.344 (versionCode 502).

# OneMate STATUS v0.1.343 (2026-12-19)
Item 58 (the five extra ideas for Electrical and Electronics).
- 1 LED resistor: the LED tip on the Electronics board (over its rated current) now also says the resistor to put in series: R = (supply − LED volts) ÷ rated mA (`ui/ElectronicsBoard.kt`, `boardTips`).
- 2 Battery life (`ui/ProSections.kt`, `BatteryLifeCard`): Electronics, folded card: capacity in mAh typed with the keypad, hours (and days) from the board current, 80 % of the capacity taken as usable.
- 3 Voltage drop: already in Safe choices > Wire (length and allowed drop) since v0.1.342, nothing new.
- 4 Three-phase: already in Protection devices (1-phase 220 V / 3-phase 400 V chips) since v0.1.342, nothing new.
- 5 Copy and Share of the numbers (`ProCopyShare`): Electrical under the live-circuit sections (volts, amps, watts, ohms, house max demand), Electronics under the board sections (supply, current, power, parts count).
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.343 (versionCode 501).

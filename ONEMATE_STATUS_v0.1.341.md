# OneMate STATUS v0.1.341 (2026-12-19)
Electrical page, House load: up/down buttons (item 56, variant A).
- `ui/ElectricalHome.kt`: new `ElecStepField` (number box + small up and down button on its right; one press = one step, holding runs on after 0.4 s every 0.09 s). No.: ±1; W: ±10 (±50 from 500 up); h/day: ±0.5 (0 to 24). Typing still works. Column header widths follow the wider boxes.
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone. The Appliance name box is now narrower.
- Version 0.1.341 (versionCode 499).

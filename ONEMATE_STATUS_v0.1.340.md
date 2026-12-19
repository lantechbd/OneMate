# OneMate STATUS v0.1.340 (2026-12-19)
Electrical page, Live circuit card (item 55).
- `ui/ElectricalHome.kt`: the three stat boxes (voltage, current, power) are typed with the number keypad (`ElecStatEdit`; `ElecField` got a last parameter `color`). Volts keep the resistance; amperes set R = V ÷ A; watts set R = V² ÷ W. The drag bar and the Ω box stay (the bar sets the volts; both end a typing).
- Animation: a running time `tick`; the wave runs inside the AC source and a soft ring breathes round it; the load glow breathes (quicker with more power) and four small spokes turn while current flows; still with no current.
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.340 (versionCode 498).

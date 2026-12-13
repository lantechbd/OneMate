# OneMate STATUS v0.1.247

Base: v0.1.246.1 (commit 23a78fe). versionCode 373, versionName 0.1.247.

## New: the standard five-step component page (all panel pages)
Pages: Ohm/Resistor, LED resistor, Capacitor, Inductor, Transformer, Diodes, Transistors (BJT), MOSFETs, ICs, Relays, Switches, Connectors, Protection, Timing, Sensors.
1. Own values: the number boxes at the top (fixed, keypad on tap) plus the type/rating drop-downs inside the panel.
2. Own circuit: the existing live panel (ON switch, flowing dots, lamp/glow, readouts, warnings).
3. Circuit Lab (new `ui/CircuitLabPanel.kt`, engine `engine/CircuitLab.kt`): mains -> fuse -> transformer -> bridge -> capacitor -> inductor -> resistor -> relay -> lamp. The page's own part is highlighted and carries the page's own value (capacitor uF, inductor mH, resistor ohm, transformer Vs, diode drop x2 for the bridge). Other blocks change to their next typical value on tap. Shows output V, current, lamp W, load bar of every part, red warnings above 100%, ripple note. Parts that are not in the chain (transistor, MOSFET, IC, switch, connector, timing, sensor) show the standard circuit with a note that they do not change the output.
4. Circuit diagram (new `ui/ComponentGraphs.kt` SchematicPanel): battery, switch, series resistor and the part, typed numbers and the formula of the page.
5. Graph (GraphPanel), always last, no button: capacitor/inductor charging curve with the 63% point, resistor/LED-resistor V-I line with the typed point, transformer input and output waves in true ratio, every other part its load against its rating (`compGauge` in CompPanel.kt).

## Keypad and answer tap
- Keypad stays hidden until a box is tapped. Closes by: the cross button above the keypad, the "close keypad" label, Next on the last box, a tap on empty page area, the start of a scroll, a tool-chip change, and now the Back key (BackHandler closes the keypad first).
- On panel pages a tap on the answer no longer sends it to the calculator. A new "Use in calculator" link beside Copy/Share does it.
- Non-panel tools keep the old behaviour.

## Honest limits
- Compose UI is NOT compiled here (kotlinc syntax check found no syntax or redeclaration errors; engine CircuitLab compiled and run: default chain gives 11.25 V, 0.391 A, 4.39 W, loads 4/17/39/62/39/31/4/88 %).
- Ripple, bridge drop and transformer secondary current (1.8 x DC) are textbook approximations; the page says so.
- Lab block values are typical presets, not datasheet values.
- The section "1" has no separate header (the fixed input boxes are section 1).
- v0.1.236-247 are unverified on the phone.

## Open
30, 3, 53 (need screenshots), 71, 56 (need description). Parked 9, 44, 80. Cancelled 58, 73.
Play Store: Data safety must list camera/ARCore.

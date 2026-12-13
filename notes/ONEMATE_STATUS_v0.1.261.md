# ONEMATE STATUS v0.1.261 (13 Dec 2026)

## Decision followed (claude/ONEMATE_DECISION_STANDARD_PAGE_MODEL.md)
The Ohm/component page is the model for every page; only what does not apply is left out. The remaining Electronics Basic pages are moved to it one step at a time; the user builds at the very end.

## Step 1 (v0.1.261) — 4 circuit pages on the standard frame (169, part 1)
- 555 timer, Op-amp, LM317, Zener now have the standard page: fixed input boxes (keypad on tap), 2 Own circuit (drawn circuit with the typed numbers and the formula, under the result card), 3 Circuit Lab, 4 Graph, 5 Result picture. No separate "circuit diagram" step on these pages because step 2 is the circuit. Export (all formats, SECTIONS chips) works as on the Ohm page.
- Graphs: 555 output wave (high/low ms, Hz; one-shot pulse when R2 = 0); Op-amp output vs input (amber non-inverting, light blue inverting, dot = Vin); LM317 Vout vs R2 with the dot; Zener output vs input.
- New file ui/GenPanel.kt (GenSchematic, GenGraph, isGenPanel); ToolKinds2.kt got panel = "gen:555" / "gen:opamp" / "gen:lm317" / "gen:zener"; GenericToolScreen.kt branches on isGenPanel. versionCode 389.

## Not done yet (169, next steps, same model)
- Colour bands + SMD resistor, Capacitor code + Inductor code (code readers: picture of the part, value from code and back), R·C·L combinations, Voltage divider, E-series, RC·RL, Reactance and resonance, Battery pack, AWG·SWG, Pinout (EL16–18).

## Caveats
- Compose is never compiled here; v0.1.258–261 are unverified on a phone. Drawings are simple vector sketches.

## Open
Medium/big: 169 (rest), 125, 158 (remaining pages), 71, 56. Parked: 9, 44, 80, 148. Waiting: phone results for 258–261, RM list check.

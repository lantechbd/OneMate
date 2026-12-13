# ONEMATE STATUS v0.1.262 (13 Dec 2026)

## Step 2 of 169 — more Electronics Basic pages on the standard model
Each page below keeps the model's fixed boxes, keypad on tap, result card, step headings in order, Result picture and export (SECTIONS chips follow the step numbers). Steps that make no sense for the page are left out; step numbers close up.

Circuit pages (own circuit drawing in step 2, Circuit Lab, Graph, Result picture):
- Divider (graph Vout vs R2), RC and RC·RL (gain vs frequency, cut-off dot; RL drawn when only L is typed), XL·XC (XL and XC curves crossing at resonance).
Part-picture pages (picture in step 2, no Circuit Lab, no graph):
- Colour bands (resistor with the typed colour numbers), Colour code (resistor with the bands of the typed Ω), SMD resistor, Capacitor code, Inductor code (chip with the code), AWG·SWG (wire cross-section to scale).
- Battery pack: cell grid in step 2, graph of charge left vs hours, no Circuit Lab.
From v0.1.261: 555, Op-amp, LM317, Zener (circuit, Circuit Lab, graph).

## Left out on purpose (said honestly)
- R·C·L combinations, E-series, Pinout (and the other Engineering tabs): no drawing yet, they stay as before. Reason: no drawing that is correct for every case was ready (Pinout needs nine connector drawings; E-series needs the value table drawn on a ruler; R·C·L needs a mixed series/parallel drawing).
- 125 (other engineering pages) needs the page list; 158 (export on the remaining non-tool pages) not started; 71, 56 have no description.

## Code
- ui/GenPanel.kt: GenSchematic, GenPicture, GenGraph, genHasLab, genHasGraph, stepNo. ui/ToolKinds2.kt: panel = "gen:…" on 11 more kinds. ui/GenericToolScreen.kt: steps numbered in order (stepAt). versionCode 391.

## Caveats
- Compose never compiled; v0.1.258–262 unverified on a phone. Drawings are simple vector sketches; the colour-band layout and chip sizes may need a look on the phone.
- The page numbers follow the page language (Bangla digits in Bangla mode).

## Open
169 (R·C·L, E-series, Pinout), 125, 158 (remaining pages), 71, 56. Parked 9, 44, 80, 148. Waiting: phone results 258–262, RM list check.

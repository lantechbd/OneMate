# OneMate STATUS v0.1.310 (2026-12-19)
K-10 step 1 (PCB: outline and footprints) on top of v0.1.309.

- New `engine/Pcb.kt`: nets of the circuit (wires, shared points, ground marks, net tags; names GND, +V, N1..), through-hole footprints per part (2.54 mm grid: resistor 10.16 mm, inductor/buzzer/battery 7.62, LED 2.54, others 5.08; gates 3 pads; controller 6 pads), designators (R1, C1, D1 ...), automatic first placement, fitted outline, ratsnest (nearest-pad joins per net), pad clash check, text store (`PcbText`).
- New `ui/PcbView.kt` (`PcbPanel`): the "PCB" button in the board's button row opens it. Green board with grid dots, copper pads with holes, names, white ratsnest lines. Drag a footprint (1.27 mm steps), Rotate, Auto place, Fit outline, W/H +-5 mm, layers 1/2/4 (only stored in this step; 6 layers stay parked). Pads too close are ringed red. Layout is kept in its own prefs (`onemate_pcb`).
- Not in this step: traces (step 2 auto-route, v0.1.311), hand routing and layers (0.1.312), SVG and rule check (0.1.313).
- Known limits: parts are matched to places by part number, so after parts are deleted and the board is reloaded, places may shift; Auto place repairs it. Not compiled, not tested on a phone, nets not run through the Python mirror.
- Version 0.1.310 (versionCode 461). Two zips (Full and Lite).

## v0.1.310 (2026-12-19)
- Done: PCB step 1.

# OneMate STATUS v0.1.400 (2026-12-24)
Everything in `notes/ONEMATE_STATUS_v0.1.399.md` (and the earlier notes) still stands.

## Standing rule (the user, 2026-12-24)
- Every new design and sample is made for the **light pages** only. The dark look stays as it is.

## What changed (light look only; the dark look keeps the old cards)
- **House load, Electrical page** (sample E152, `ElectricalHome.kt`):
  - `HouseSummaryCard`: MAX DEMAND in kW, "of X kW connected · rule", a gear (EqSoft circle) that opens the settings, one bar coloured by appliance with a legend, tiles Main current / Main breaker / Units per month / Bill per month.
  - `HouseListCard`: "Appliances · N", "Sample list" link, one row per appliance (coloured icon tile, name, "count × W · h/day", thin bar, total W, chevron), QUICK ADD chips Light, Fan, AC, Fridge, Other (a new row opens its sheet at once).
  - `HouseEditSheet` (bottom sheet in a Dialog): name typed in place, How many / Power / Hours a day with − and + (hold runs on) and the number typed with the phone keyboard, TYPE chips, AC SIZE (TON) chips and the AC kind chips, Delete (soft red) and Done (soft blue).
  - The old second card is now "House settings" behind the gear (supply V, demand rule, tariff, slabs, other charges, notes); its six stat boxes are hidden in light because the summary card shows them.
  - Calculations unchanged (same `HouseDemand`, `SlabBill`, breaker rule, saved rows).
- **Circuit Lab** (sample E153-B, `CircuitLabPanel.kt`, every page that shows the Lab):
  - `LabResultLight` on top: OUTPUT AT THE LAMP big, state chip (good green / dim amber / above the lamp red), tiles Current, Lamp W with %, Ripple.
  - `LabCircuitLight`: 3 × 3 big blocks (Mains Fuse Transformer / Bridge Capacitor Inductor / Resistor Relay Lamp), 88 dp, white with soft shadow; the chosen block soft blue with a 2 dp blue edge; 2 dp wires (L red, N blue before the bridge, DC + orange, DC − dark grey after) with a running dot; wire key under the grid.
  - `LabLoadsLight`: LOAD OF EACH PART in its own white card (green below 80 %, amber to 100 %, red above).
  - Editor box, import button, warnings and the ripple note unchanged.
- Version 0.1.400 (versionCode 578). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: Electrical page House load (gear, list, sheet, quick add, delete), Circuit Lab on the Electrical page and on a component page (tap a block, type a value, chips).
- Open list as in v0.1.397.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

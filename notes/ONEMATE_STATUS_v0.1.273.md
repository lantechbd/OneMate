# ONEMATE STATUS v0.1.273 (14 Dec 2026)

User: "All final" (build everything left in the serial list in one go).

## Done in v0.1.273
- E10 Solar, E11 Motor, E12 Transformer, E13 PF capacitor, E14 Generator, E16 AWG and mm2: step 2 "Steps of the answer" chain pictures read from the engine's own rows (`chainSpec` in ui/GenPanel.kt: gen:solar, gen:motor, gen:xfmr, gen:pfcap, gen:gensize, gen:awgmm) with samples. Battery box on Solar shows "-" when no battery voltage/days are typed.
- E15 (R series/parallel) and ALL Electrical Advanced pages in `electricalKinds()` (47 kinds, E17 to E62 that have a calculator: star-delta, mesh, Thevenin, RLC, THD, unbalance, motor, starter, VFD, tests, rewinding, short circuit, cable heat, earthing, loop, CT, lightning, conduit, busbar, demand, lighting, fan/AC, pump, sag, energy saving, solar pump, PV strings, battery bank, EV, IP code, wire colours, test checklist, per unit, load flow, IDMT, substation, grounding grid, cable pulling, signal scaling, heater/lift, net metering, energy audit, generator fuel, power quality) now use the plain standard page (`gen:plain`: frame, sample numbers, step 2 "Answer", Result picture, export). No drawings yet on these.
- Left out on purpose: Arc flash (E35, Partial and safety-critical: a sample number must not look like a real incident-energy value). E46 and E49 have no calculator.
- sampleOf now also tries 100 as the sample; a page whose blanks cannot give an answer with 1, 2, 10 or 100 keeps its boxes empty (this can happen on some Advanced pages; send a screenshot and I give it a real sample).
- versionCode 402.

## Next
Drawings for Advanced pages one by one (exact ones only), Mechanical Advanced 70, Civil Advanced 97 (waiting for user's screenshots), 172 Ohm sample.

## Caveats
- Compose never compiled here; v0.1.258-273 unverified on phone.

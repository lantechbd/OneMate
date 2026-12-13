# ONEMATE STATUS v0.1.270 (14 Dec 2026)

## Done in v0.1.270 (serial E3)
- E3 kW to A (current from kW, kVA, HP): step 2 "From kW to amps" is a step picture with the same formulas as the engine: output kW / efficiency = input kW; input kW / pf = kVA; input kW / (V x pf) = 1-phase current; input kW / (sqrt(3) x V x pf) = 3-phase line current. Panel gen:kwflow (ui/GenPanel.kt); sample 5 kW, 230 V, pf 0.8, 90 % (GenericToolScreen.sampleOf). HP stays in the answer card (kW / 0.746). No Circuit Lab or graph. versionCode 399.

## Next in serial order
E4 cable size, E5 voltage drop, E6 MCB, E7 house load, E8 bill, E9 IPS/UPS, E10 solar, E11 motor, E12 transformer, E13 PF capacitor, E14, E16, E15, E17...

## Caveats
- Compose never compiled here; v0.1.258-270 unverified on phone.

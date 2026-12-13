# ONEMATE STATUS v0.1.274 (14 Dec 2026)

User: "continue the rest now" (the wait-for-ফাইনাল rule was lifted for this project on 14 Dec).

## Done in v0.1.274
- 43 Electrical Advanced pages moved from the plain frame (`gen:plain`) to answer-chain pictures (`gen:adv_<function>`): star-delta both ways, mesh, Thevenin, RLC, THD, unbalance, motor speed, starter, VFD, OC/SC tests, transformer efficiency, rewinding, short circuit, cable heat, earthing, earth loop, CT, lightning, conduit, busbar, demand, lighting, fan/AC, pump motor, line sag, energy saving, solar pump, PV strings, battery bank, EV charging, per unit, load flow, IDMT, substation, ground grid, cable pulling, signal scaling, heater/lift, net metering, energy audit, generator fuel, power quality.
- The chain keys are the exact row labels written by the engine (new file ui/GenAdvChains.kt, generated from engine/ElectricalAdvTools.kt), so picture and answer cannot disagree. Rows the engine leaves out (a skipped option) are left out of the picture too (`keys.filter` in GenPanel).
- Unchanged on purpose: RC/RL transient (already on cap/ind pages), Motor capacitor (one row only, stays plain), Arc flash (safety-critical, left out), IP code, Wire colours, Test checklist (lists, not calculators).
- versionCode 403.

## Next
Exact drawings (not only boxes) for a few Advanced pages where a formula-exact picture is safe (star-delta, Thevenin, RLC phasor, unbalance bars), Mechanical Advanced 70 and Civil Advanced 97 (need user screenshots), 172 Ohm sample.

## Caveats
- Compose never compiled here; v0.1.258-274 unverified on phone.
- The Advanced pages still use sample numbers found by trial (1, 2, 10, 100); some may stay empty. Send a screenshot.
- Arc flash sample deliberately absent.

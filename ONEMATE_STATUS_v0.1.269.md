# ONEMATE STATUS v0.1.269 (14 Dec 2026)

## Done in v0.1.269 (serial E2)
- E2 AC power and 3-phase: step 2 is now a power triangle picture (P along the bottom, Q up, S the slope, angle phi, values written under it). Exact from the engine formulas: S = V*I (3-phase: sqrt(3)*V*I), P = S*pf, Q = S*sqrt(1-pf^2). Panels gen:ptri / gen:ptri3 (ui/GenPanel.kt), samples 230 V, 10 A, pf 0.8 and 400 V, 10 A, pf 0.8 (GenericToolScreen.sampleOf). No Circuit Lab or graph on these pages (not exact enough to draw). versionCode 398.

## Next in serial order
E3 kW/kVA/HP to current, E4 cable size, E5 voltage drop, E6 MCB, E7 house load, E8 bill, E9 IPS/UPS, E10 solar, E11 motor, E12 transformer, E13 PF capacitor (then E14, E16, E15, E17...). See ONEMATE_SERIAL_PENDING_PAGES.md.

## Caveats
- Compose never compiled here; v0.1.258-269 unverified on phone.

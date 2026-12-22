# OneMate STATUS v0.1.378 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.377.md` still stands. This build is a code audit; the look is unchanged.

## What the audit checked
- Physical constants (`Sci.kt`, `Formulas.kt` CONSTANTS) against CODATA 2018.
- Unit factors (`UnitConvert.kt`, `UnitExpr.kt`): length, area, volume, mass, time, speed, pressure, energy, power, force, torque, density, flow, fuel (with the inverse units), viscosity, luminance, radioactivity, typography.
- Electrical (`ElectricalTools.kt`, `ElectricalAdvTools.kt`): motor current, voltage drop and cable size, losses, breaker, energy bill, backup, solar, PF capacitor, generator, AWG, star-delta, Thevenin, RLC, RC/RL, THD, unbalance, motor speed, starter, transformer tests and efficiency, short circuit, earthing rod, loop impedance, CT, IDMT, lightning, arc flash (Lee), conduit fill, demand, lighting, sag, cable pulling, solar pump, strings, battery bank, EV, net metering.
- Electronics (555, op-amp, transistor, dB, RF, filters, noise), Finance (TVM, loan, NPV, IRR, depreciation), Geometry, Mechanical (metal weight, belt, chain, spring with Wahl, bolt torque, ISO thread, speed and feed, fits, cylinder, pipe flow with Swamee-Jain, AC load), Civil bar weight (d²/162), Medical (BMI, BSA, Devine, Mifflin-St Jeor, CKD-EPI 2021, Cockcroft-Gault), Agriculture (land units, NPK with urea/TSP/MOP/DAP, P₂O₅/K₂O factors), Statistics (population and sample deviation), Chemistry (all 118 atomic masses).
- Integer division mistakes, Bengali text inside code comments, `t()` calls without Bangla, secrets, cleartext links, permissions (only INTERNET and coarse location).

## What was fixed
- **Magnetic moments** μe, μn, μμ are negative (CODATA): sign added in the constant value and its info line (`Sci.kt`). μp stays positive.
- **Margin tool** (`Finance.margin`): a markup of 100 % or more gave an error; now the markup price is shown with the note that only the margin must stay below 100 %.
- **Code comments** with Bangla letters or digits rewritten in English (`CircuitLabPanel.kt`, `ScanClean.kt`, `UnitExpr.kt`, `Countries.kt`). App text unchanged.
- Version 0.1.378 (versionCode 548). `google-services.json` inside both zips, not in GitHub.

## Left as it is (on purpose)
- Radiation group treats Gy and Sv 1 : 1 (true for X-ray and gamma only).
- `t("For ", "")` in the battery panel: the Bangla sentence puts "ঘণ্টার জন্য" after the number.

## SWITCHED OFF (kept in the source; also listed at the top of `ui/Features.kt`)
1. Measure tools: Lite build only (`onemate.measure=false`).
2. Draw / handwriting pad: Lite build only (`onemate.draw=false`).
3. Page-word row under the header: all builds (`Features.pageWordsRow = false`, v0.1.365).
4. Mouse pad outlines: default off (`UiSettings.padStroke = false`, v0.1.368).
5. Word row of the expanded Scientific keyboard, light look (`Features.expandWordRow = false`, v0.1.369).

## Not done / to check
- Not compiled and the 65 unit tests not run (no Gradle plugins here). Check on a phone: constants μe μn μμ (now minus), Margin with 150 %.
- Not every one of the 121 engine files was read line by line; the larger tool families were checked by their formulas. Medical/Agri advanced pages (MedicalAdv*, AgriAdv*) and the CAS were checked only by search patterns.
- Open: the same light style for History, Settings and the customer page; 3 dp corners for the small Scientific keypad; DEG / RAD / GRAD on the expanded keyboard; 3 : 2 line on the expanded keyboard; the two Scientific files; Electrical, Electronics, CNC samples; landscape and one-hand checks.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

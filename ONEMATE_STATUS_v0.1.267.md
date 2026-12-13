# ONEMATE STATUS v0.1.267 (14 Dec 2026)

## Done in v0.1.267
- Sample numbers on every standard page (panel != null): `sampleOf(k)` in GenericToolScreen.kt. Blank boxes get 1 (else 2, else 10) when the page then gives a real answer; fixed real samples for pages that need codes/choices (colour bands 4-band brown-black-red-gold, E-series 4700 Ω E24, R·C·L three resistors, SMD 472, capacitor 104, inductor 472, AWG 1 mm, colour code 4700 Ω, pinout 3).
- Not applied to: the Ohm page (own defaults), pages without a live panel (incl. all Medical pages, so no sample doses appear).
- While the numbers are still the untouched sample: a line "Sample numbers are shown. Tap a box and type your own." and the answer is NOT kept in History (`ReportResult(record = ...)` in ResultPanel.kt, default true; all other call sites unchanged).
- Last typed values restore as before, but a blank saved from an older build no longer wipes the sample.
- Default button returns the page to its sample. versionCode 396.

## Caveats
- Compose never compiled here; v0.1.258-267 unverified on phone. A sample of 1 on some pages (e.g. 1 Ω, 1 µF) gives odd-sized but valid answers; tell me which pages need nicer numbers.

## Open
125 (screenshots from user), 71, 56. Parked 9, 44, 80, 148, 158 Periodic/Measure.

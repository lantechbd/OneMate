# OneMate STATUS v0.1.411 (2026-12-25)
Everything in `notes/ONEMATE_STATUS_v0.1.410.md` (and the earlier notes) still stands.

## What changed (light look only; the dark look is unchanged)
- **Electrical page sections numbered** (samples E164-B, E165; `ElectricalHome.kt`, `ProSections.kt`):
  - Live circuit carries a blue **1** before its title.
  - Every section below is its own white card with a soft shadow, radius 22, the number in blue on the left (no circle), title 17, note 12, a blue chevron in a soft blue circle: 2 Circuit Lab, 3 Load as a resistor, 4 Source and load diagram, 5 Graph, 6 Result picture, 7 Safe choices, 8 Running cost, 9 Protection devices, 10 UPS / IPS and battery, 11 House load (numbers follow the sections shown; Load as a resistor and the diagram/graph/picture show only with a load above zero).
  - All sections are **open at the start**; each closes with its chevron. House load is now a section too (light only).
  - `ProFold` new parameter `num` (Bangla digits, as the section heads; default ""); `ProSections` new parameter `numFrom` (default 0) and returns the next number. `sectionDigits(n)` added in `ProSections.kt`.
- **Live circuit boxes** (`ElecStatEdit`, `ElecField` new `look`): Voltage, Current, Power are white boxes with a soft shadow, the number bigger on them; Load resistance is a white box with a soft shadow (120 dp).
- **Import the load of the live circuit** button is soft blue with blue text (PIN 1).
- **Export sheet** (sample E168, `PageExport.kt`):
  - Light look: PDF · Editable text, PNG, JPG and their small badges are white boxes with a soft shadow; the chosen kind stays soft blue; Save is white with a shadow; Share soft blue.
  - **SECTIONS TO SAVE · N chosen** with All · None, then a short white box (about five rows, scrolls inside) with number, name and a tick box. All are chosen at the start. With none chosen Save / Share say "Choose at least one section".
  - The Electrical page passes its sections (`PageExportLayer` new parameter `sink`); section 1 is named Live circuit (`SectionSink.firstTitle`). An end mark (`END_SECTION`) stops House load before the copy row, the tiles and the note.
  - The tool pages that already had section chips (GenericToolScreen) show the same list in the light look.
- Version 0.1.411 (versionCode 590). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled here. Check on the phone: Electrical page numbers and white cards; the export sheet list; save of 1–2 chosen sections as PNG and PDF.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

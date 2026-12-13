# ONEMATE STATUS v0.1.260 (13 Dec 2026)

## What is new in v0.1.260 (168)
- Export/share sheet: PNG and JPG sit side by side on one line.
- New SECTIONS row: "All" plus one chip for every numbered section heading of the page (the count grows automatically, wraps onto more lines). Multi-select; "All" resets.
- Chosen sections are joined one after another under the OneMate bar + Engineering row (always included). Works for PDF picture, PDF editable text, PNG, JPG and Share.
- Chip 1 = inputs and answer part (above the first numbered heading); other chips follow the step numbers of the page.
- Row is shown only on pages that have numbered headings (Ohm and the component pages).

## Code
- PageExport.kt: SectionMark, SectionSink, LocalSectionSink, cropSections, capturePage/runPageExport `sink`, sheet UI.
- CircuitLabPanel.kt: SectionHead reports itself; sectionNumberShown helper.
- GenericToolScreen.kt: sink provided and passed. ChromePage.kt: probe.lead.
- versionCode 388.

## Caveats
- Compose is never compiled here; not yet tested on phone.
- Section cut points come from heading positions at scroll 0.

## Open
Small: 30, 3, 53. Medium/big: 71, 56, 125, 158 (export on remaining pages). Parked: 9, 44, 80, 148. Waiting: phone results for 0.1.258–260, RM list check.

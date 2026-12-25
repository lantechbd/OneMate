# OneMate STATUS v0.1.412 (2026-12-25)
Everything in `notes/ONEMATE_STATUS_v0.1.411.md` (and the earlier notes) still stands.

## Owner's rule from this build on
**No outline (stroke) round boxes. A box is set apart only by the soft shadow (`whiteSoft`).** A chosen item is soft blue, an empty tick or radio is a soft grey fill (#E8EBEF), a chosen one blue.

## What changed (light look only; the dark look is unchanged)
- **Protection devices facts** (sample E170-A, `ProtectionPanel.kt` `Fact`, `factIcon`): each fact is a white row with the soft shadow: an icon in a soft blue square (gauge for rating / for you, wave for curve, bolt for breaking capacity, plug for poles, drop for sensitivity, lines for type), the name, the main value big (18) and the rest small. `Fact` new parameters `big`, `sub` (light only; the dark look keeps the whole text). The device card is a pale card #F7F9FC without a shadow so the white rows stand out.
- **Header icons** (sample E171, `ToolParts.kt`, `ReferenceNote.kt`, `PageExport.kt`): the warning, download and pages icons are the Mate blue (`WhiteLook.Accent`) on every page; stroke 1.8 for the header icons (warning, download, pages, search); the home four squares next to OneMate stroke 1.8 (`CalcDisplay.kt`).
- **Circuit Lab** (sample E175, `CircuitLabPanel.kt`): no big grey box round the nine blocks; every block has the soft shadow; the chosen block is soft blue with no blue line; the running dot on the wire is filled (no ring); Current, Lamp and Ripple are white tiles with the soft shadow.
- **Source and load diagram** (sample E179, `ComponentGraphs.kt` `OhmSchematicLight`): no grey box; a faint grid (12 dp, laid from the middle) in a rounded box whose edge is drawn like the grid lines; S1 under the switch, Source and Load inside the loop; the drawing sits in the middle of the box.
- **No outlines** (sample E174): House settings demand rule (chosen soft blue, others white with shadow, radio as a fill), "+ Add a slab" white with shadow; export section list tick boxes as fills; UPS / IPS choice without a line; resistor band dots with a soft shadow instead of a grey ring.
- Version 0.1.412 (versionCode 591). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled here. Check on the phone: Protection devices rows, header icons on Electrical / Convert / a tool page, Circuit Lab, Source and load diagram, House settings.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

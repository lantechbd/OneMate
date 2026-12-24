# OneMate STATUS v0.1.401 (2026-12-24)
Everything in `notes/ONEMATE_STATUS_v0.1.400.md` (and the earlier notes) still stands.

## Standing rule
- Every new design and sample is for the light pages only; the dark look stays as it is.

## What changed (light look only)
- **Fold cards** (`ProSections.kt` `ProFold`): white card with soft shadow; a blue chevron in a soft blue circle instead of the amber ▸ / ▾.
- **Load as a resistor** (E154-B, `ResistorPanel.kt` `ResistorLightBody`, every page that uses `ResistorPanel`): big drawing with a colour dot, value and meaning for each band; tiles Market value and Range; tiles Type and Watt (tap opens the same lists as before); BANDS 3·4·5·6 and TOLERANCE in one white card; POWER CHECK card (load W of the rating, %, bar green / amber above 2/3 / red above 100 %, mark at 2/3, chips min and good ✓ that set the watt).
- **Source and load diagram** (E155-A, `ComponentGraphs.kt` `OhmSchematicLight`, only the Ohm diagram id "resistor"): battery, switch S1, zigzag load, blue current arrows, pills 12 V red / A blue / Ω purple and W orange text; FORMULA lines I = V ÷ R and P = V × I with the numbers; four value tiles V A Ω W.
- **Graph** (E156-1, `OhmGraph`): V–I / P–I switch as a light segment row, blue line with soft fill, ringed blue dot, dark label with V · A and W at that point, a finger on the graph moves the point along the line; tiles Slope = R and "Drag on the graph".
- **Result picture** (E156-2.5): new `ResultScenes.cardBoard` (engine/Scene.kt): ring logo tile, "One" blue "Mate" #E58A00, date, title, kind + typed values, answers as 2-column tiles with coloured left bar, stamp line. `ResultPanel` embedded in the light look shows it on a white card with soft shadow (no edge), buttons Save (export sheet) · Share (share sheet) · Copy (copy picture) in the soft blue style, PICTURE White / Soft blue / Black. Saved and shared files are this same card. The full-screen result picture and the dark look are unchanged.
- **Safe choices** (E157-B, `SafeChoicesPanel.kt`): tabs Wire · Fuse · Supply · Split (Split only when the power needs it, `SafeState.tab`); big GOOD answer card for the open tab; only the open card shows; GOOD cells soft green, NOT BELOW soft amber; "THE REST AT A GLANCE" card, a tap opens that tab.
- **Running cost** (E158-1, `CostLight`): COST / MONTH big in ৳, the line W × h × rate, tiles per hour / day / month with kWh and ৳, Use a day − / + and chips 1 3 6 12 24 h, Rate per unit box (same keypad), HOW TO SAVE: what one hour less a day saves a month.
- **Protection devices** (E158-2, `ProtectChainLight`): FROM THE METER TO THE LOAD: isolator (blue), MCB/MCCB (green), RCBO/RCCB or RCD 30 mA (red), SPD Type 2 (purple) on a line with size and what each does, then the load; Where Home / Bath-outdoor / Shop with a note (`SafeState.place`); blue line with the smallest copper wire for the breaker. The device cards under it are as before.
- Version 0.1.401 (versionCode 579). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. v0.1.389–v0.1.401 not yet confirmed by the user.
- The Result picture has no formula line (the data of a page has no formula); the kind and the typed values stand under the title.
- Check on the phone: Electrical page and Ohm page sections in the light look.
- Next: UPS / IPS and battery sample (E159), asked by the user.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

# OneMate STATUS v0.1.402 (2026-12-24)
Everything in `notes/ONEMATE_STATUS_v0.1.401.md` (and the earlier notes) still stands.

## Standing rule
- Every new design and sample is for the light pages only; the dark look stays as it is.

## What changed (light look only)
- **UPS / IPS and battery** (E159, `ProtectionPanel.kt` `UpsLight`): YOUR BACKUP KIT (IPS VA and system V, battery count × Ah, charger A, cable mm² · fuse A, "● N h backup"); setup card (Resistive / Electronic / Motor with the power factor, Backup time − / + with the same keypad box, chips 30 min 1 2 4 8 h, Lead-acid / Lithium); BACKUP BY BATTERY SIZE (100–300 Ah and the worked-out size at the same system V, bars, a dark mark at the asked hours; the rows are information only, a tap does nothing); cards UPS / IPS size (GOOD / NOT BELOW, system voltage line, surge note), Battery (bank of 12 V blocks drawn in series, GOOD / NOT BELOW, CHARGE USED bar with the 50 % / 80 % limit mark, run time), Charger, Battery cable and fuse, UPS or IPS? (UPS picked for electronic load with 1 h or less, else IPS, blue edge on the pick). Same `Protect.ups` numbers.
- **House settings** (E160, `ElectricalHome.kt`, behind ⚙ of House load): head with close; 1 Supply 220 / 230 / 240 / Own (box for own); 2 Demand rule as four radio rows with one line each, Own % box, tiles Demand used and Max demand (A, breaker), ⓘ note; 3 Electricity bill One price / By slabs, BERC 2026 reset line, slab table (to and price boxes, used bar, units, ৳, remove), lifeline row with "used / not used", + Add a slab; 4 Other charges (demand per kW, fixed, VAT); 5 Your bill as a receipt with the total; 6 Safety check (everything together vs main breaker, four rules). Same calculations and saved values.
- **No double sections on the Electrical page**: the house copy of Source and load diagram, Graph, Result picture, Safe choices, Protection devices, UPS / IPS (and its 50 V banner) is not shown in the light look; the live-circuit ones above stay, Copy numbers / Share stays. What mattered from them is kept in a new **MAIN BOARD FOR THIS HOUSE** card under the appliance list (`HouseMainBoardCard`): main cable mm² (copper, not below), main breaker A · 2P, RCCB 30 mA · A, SPD Type 2. The dark look still shows the house sections.
- Version 0.1.402 (versionCode 580). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. v0.1.389–v0.1.402 not yet confirmed by the user.
- Check on the phone: UPS card, House settings (⚙), main board card, that the lower sections are gone.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

# OneMate STATUS v0.1.251 (13 Dec 2026)

Base: v0.1.250 (commit c4dd841). versionCode 378. Compose not compiled here; kotlinc syntax check of new UI files clean; engine (SafeChoice, Protect) compiled and tested against the sample numbers.

## Done (Ohm page only)
- 141: step 9 "Protection devices": 1-phase 220 V / 3-phase 400 V switch; chain Isolator -> MCB -> RCBO/RCCB -> load; cards for MCB, MCCB (shown as needed when 1.25 x current > 125 A), RCCB/RCD, RCBO, fuse, ELCB, SPD, overload relay, isolator, each with rating, curve, breaking capacity, poles, type and a tag. MCB wire check against step 7.
- 142: step 10 "UPS / IPS and battery": load type (PF 1.0 / 0.8 / 0.6), backup hours typed, lead-acid or lithium; UPS size, system voltage, battery Ah (good / not below), run time, charger, battery cable and fuse, UPS vs IPS note.
- Folding: every card of steps 7, 9 and 10 can be folded with a tap on its head (all open at start); "Hide all / Show all" per step; state kept while the page is open (SafeState.folded).
- New: engine/Protect.kt, ui/ProtectionPanel.kt; SubCard/FoldBar in SafeChoicesPanel.kt.

## Caveats
- All figures are careful general values, not a local code; stated on the page.
- Compose not compiled; unverified on phone.
- Fold state is not saved after leaving the page.

## Open
- 30, 3, 53 need phone screenshots; 71, 56 need user description; 125 big. Parked: 9, 44, 80. Cancelled: 58, 73.
- Waiting on user: phone result of v0.1.250 / v0.1.251.
- Play Store: Data safety must list camera/ARCore.

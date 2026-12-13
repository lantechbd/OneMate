# OneMate STATUS v0.1.250 (13 Dec 2026)

Base: v0.1.249 (commit 64863bb). versionCode 377. Compose not compiled here; kotlinc syntax check of the new/edited UI files showed no syntax or redeclaration errors; SafeChoice engine compiled and tested with kotlinc.

## Done (Ohm page only, hasResistor)
- 133: nearest good watt rating + "below this it will overheat" with tap chips (ResistorPanel.kt, shown only when the chosen rating is too small).
- 134: step 7 "Safe choices" wire card: copper and aluminium, GOOD / NOT BELOW in mm2 with AWG and SWG, open air or conduit, optional length with allowed drop (1/3/5 %).
- 140: strands row (Solid, 3, 7, 19, 26, 27, 76) shows each strand diameter and n/SWG form; "More units" shows diameter in mm, inch and kcmil. (No picture sample was shown for 140 before the build.)
- 135: fuse (GOOD = first standard fuse of at least 1.25 x current), warning when the fuse is bigger than the wire carries, MCB line or "no MCB fits".
- 136: split of the power into equal parallel resistors (only above 50 W).
- 138: transformer / supply size in VA (load + 25 %, next standard size).
- 139: red warning above 50 V.
- 137: step 8 running cost: hours per day (default 8) and rate per kWh typed by the user (no default rate; cost shows a dash until typed).
- New engine file engine/SafeChoice.kt; new ui/SafeChoicesPanel.kt; SafeState holder in GenericToolScreen; typed values use the Lab keypad holder (keys len, hours, rate).

## Caveats
- Wire table is a careful general table (copper free air; conduit x0.6; aluminium x0.45), not a code table. Stated on the page.
- Compose not compiled; unverified on phone.

## Open
- Requested, not built: all protection devices (MCB, MCCB, RCD/RCCB, RCBO, ELCB, SPD, fuses, ...) with their data; UPS/IPS size suggestion. Need sample pictures first.
- 30, 3, 53 need phone screenshots; 71, 56 need user description; 125 big. Parked: 9, 44, 80. Cancelled: 58, 73.
- Play Store: Data safety must list camera/ARCore.

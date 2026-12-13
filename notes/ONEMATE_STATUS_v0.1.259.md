# OneMate STATUS v0.1.259 (13 Dec 2026)

Base: v0.1.258 (commit fe63130). versionCode 387. Compose not compiled here; bracket balance and kotlinc syntax grep clean on edited files. v0.1.258 phone result not yet reported. The user said "decide yourself" for the open questions, so: CE clears the box in use, a changed quantity clears its box, all five items in one version.

## Done
- 163 keypad (all box tools, ToolKeypadCompact): no 00 key; bottom of the third digit column is AC; right column is delete, CE, tall Next (signed tools: CE and ± share the CE row). The amber close bar above the keypad on panel pages is removed ("close keypad" in the INPUTS row and a tap outside still close it).
- 164 units on the Ohm page: voltage µV, mV, V, kV, MV; current nA, µA, mA, A, kA; resistance mΩ, Ω, kΩ, MΩ. Older saved unit numbers are moved one place on first open (an old save has no "#slots" record).
- 165 Ohm page: the name of each input box ("Voltage ▾") opens a list of Voltage / Current / Resistance. The third quantity is the answer (RESULT shows V, I or R; R keeps its Ω/kΩ/MΩ switch). Choosing a quantity that is already in the other box swaps the two boxes with their numbers and units; a new quantity clears the box and starts at V, A or Ω. A typed resistance is turned into voltage or current inside (V = I × R, I = V ÷ R), so every step below (Circuit Lab, schematic, graph, safe choices, cost, protection, UPS) keeps working. Resistance 0 with a voltage gives the note "Resistance cannot be zero". The slots are remembered. Reset puts V and I back.
- 166 Result picture (step 6): the drag grip that resized the board is gone, so a touch there while scrolling no longer resizes it.
- 167 Wire card (step 7): new line "Shop size: Copper X RM · Alum. Y RM" = the smallest common shop size not below the GOOD area (list 1, 1.3, 1.5, 2, 3, 4, 6, 10, 16, 25, 35, 50, 70, 95; above 95 says ask the supplier), with a note that brands differ and the real cable area must not be below GOOD. The list is my assumption from shop listings, not an official table.

## Not changed / notes
- 71, 56 need the user's description; 125 needs a concrete page list.
- RM is the nominal size marked on the cable (about its mm²); its full form and the full brand tables are not confirmed.
- Compose not compiled; unverified on phone. Check: keypad layout, name menu on the Ohm boxes (swap, clear, units), RESULT for V and I, old saved Ohm values after the unit lists grew, shop size line.

## Open
- 30, 3, 53 need phone screenshots; 71, 56 need user description; 125 big. Parked: 9, 44, 80, 148. Cancelled: 58, 73, 150, 153, 159.
- Play Store: Data safety must list camera/ARCore; same reference-only note in Terms; have a lawyer read it.

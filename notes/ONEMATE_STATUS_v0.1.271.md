# ONEMATE STATUS v0.1.271 (14 Dec 2026)

## Done in v0.1.271 (serial E4)
- E4 Cable size: step 2 "Cable and drop" = supply, cable (length, current, arrow) and load, the allowed drop in volts, and the three cable sizes (copper 1-phase, copper 3-phase, aluminium 1-phase). The sizes are read from the engine's own answer (`Electrical.cableSize`), so picture and answer cannot differ. A line states that this is sized by voltage drop only and the cable's current rating must be checked too. Panel gen:cable (ui/GenPanel.kt); sample 20 A, 30 m, 230 V, 3 % (GenericToolScreen.sampleOf). No Circuit Lab or graph. versionCode 400.

## Next in serial order
E5 voltage drop, E6 MCB, E7 house load, E8 bill, E9 IPS/UPS, E10 solar, E11 motor, E12 transformer, E13 PF capacitor, E14, E16, E15, E17...

## Caveats
- Compose never compiled here; v0.1.258-271 unverified on phone.

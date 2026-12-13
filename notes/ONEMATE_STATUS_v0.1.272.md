# ONEMATE STATUS v0.1.272 (14 Dec 2026)

## Done in v0.1.272 (serial E5 to E9; user wrote "6 to 9")
- E5 Voltage drop, E6 MCB and fuse, E7 House load, E8 Bill and cost, E9 IPS/UPS backup: step 2 "Steps of the answer" is a chain of boxes (arrows between, last box amber) read from the engine's own answer rows (`Electrical.voltageDrop/breaker/houseLoad/bill/backup`), so the picture cannot disagree with the answer. Panels gen:vdrop, gen:mcb, gen:house, gen:bill, gen:backup (ui/GenPanel.kt `chainSpec`). The engine's note (e.g. MCB: the cable must carry at least the breaker rating) is shown under the chain.
- Samples: volt drop 20 A, 30 m, 4 mm2, 230 V; MCB 3000 W, 230 V, pf 0.9; house 400/300/500/1500 W, 70 %, 230 V; bill 100 W, 8 h, 30 days, price 10; backup 12 V, 150 Ah, 2 batteries, 300 W, 85 %, 80 %. No Circuit Lab or graph. versionCode 401.

## Next in serial order
E10 solar, E11 motor, E12 transformer, E13 PF capacitor, E14, E16, E15, E17...

## Caveats
- Compose never compiled here; v0.1.258-272 unverified on phone. The chain is a plain boxes picture, not a circuit drawing.

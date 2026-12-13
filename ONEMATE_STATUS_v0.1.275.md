# ONEMATE STATUS v0.1.275 (14 Dec 2026)

User: "2" (serial 2 of the copy list: exact drawn pictures for Advanced pages).

## Done in v0.1.275
- New file ui/GenAdvDraw.kt (`AdvDrawing`), shown above the answer chain on 5 Electrical Advanced pages (hook in GenPanel chain branch, `ADV_DRAWN`):
  - E17 delta to star and star to delta: delta triangle (Rab, Rbc, Rca) and star (Ra, Rb, Rc) side by side with an arrow to the result; typed side from the boxes, result side from the engine rows.
  - E18 Thevenin: source + R1 + R2 on the left, Vth in series with Rth on the right (load not drawn; load rows stay in the answer).
  - E19 RLC: impedance triangle (R along, X = XL - XC up or down, Z, angle) scaled to fit; XL and XC written below.
  - E22 unbalance: three bars A, B, C with the average line.
- Every number comes from the typed boxes or the engine rows; nothing is recomputed in the drawing except bar and triangle scaling.
- versionCode 404.

## Not drawn on purpose
Everything else on Advanced stays as answer chains. Arc flash still left out (safety).

## Next
Mechanical Advanced 70 and Civil Advanced 97 (need user screenshots), 172 Ohm sample, further exact drawings only where a formula-exact picture exists.

## Caveats
- Compose never compiled here; v0.1.258-275 unverified on phone. The drawings use `rememberTextMeasurer` and `drawText` (androidx.compose.ui.text); if the build says unresolved, send the error and it is fixed as 0.1.275.1.

# OneMate STATUS v0.1.428 (2026-12-26) — Khata customer page and blinking number in Mate blue
Everything in `notes/ONEMATE_STATUS_v0.1.427.md` (and the earlier notes) still stands (Firebase `settings_push` how-to there).

## Changed (simple light look only)
- KD-A, Khata customer page (`LedgerPage`, Khata.kt):
  - Export and Statement: small white buttons with an icon, Mate blue (`LedgerTopButton`).
  - Customer card: soft shadow; phone number without the grey box, with a small phone sign.
  - Call / WhatsApp / SMS / Remind tiles: white with soft shadow, icon and word Mate blue (`ActionTile`, KhataExtras.kt).
  - Edit in Mate blue; Delete customer stays red.
  - Bottom buttons (`LedgerSoftButton`): Gave credit = soft red #FDECEA with #C5221F, Got payment = soft green #E6F4EA with #137333; arrow (up / down) in a white circle; small second line "আমি দিলাম" / "আমি পেলাম" in English mode.
  - The avatar keeps the name colour of the customer list.
- BL1, blinking saved number and the text cursor (CalcDisplay.kt): `BlinkInk` = Mate blue in the light look (amber otherwise); the blink fill is lighter (0.05–0.21 alpha) so it reads as the soft blue of the equals key.
- Version 0.1.428 (versionCode 615).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

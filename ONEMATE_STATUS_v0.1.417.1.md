# OneMate STATUS v0.1.417.1 (2026-12-25) — boxes stand out on the phone, as in the samples
Everything in `notes/ONEMATE_STATUS_v0.1.417.md` (and the earlier notes) still stands.

## Fixed
- **Circuit Lab blocks (and every white box on white) did not stand out** (owner, phone screenshot): Android dims the colour of an elevation shadow, so `whiteLift` (7 dp) looked almost flat. From Android 9 (API 28) `whiteLift` now paints the shadow itself with `Paint.setShadowLayer` — 0 4 dp, blur 7 dp radius (14 dp in the samples), colour #1E283C at 14 % — the same as the approved samples. Android 8 keeps the old elevation shadow.
- Because `whiteBox` uses `whiteLift`, this reaches every place changed in v0.1.415 too: Circuit Lab blocks and tiles, House load tiles, device cards and rows, chips, segmented tracks, graph / cost / UPS tiles — on Electrical and on the Electronics page (Circuit Lab and the other shared sections).
- No outline anywhere; only the shadow.
- Version 0.1.417.1 (versionCode 600).

## Waiting
- 53 / 54 Electronics page in the Electrical style with six header icons (sample X2 passed): waiting for "ফাইনাল".

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

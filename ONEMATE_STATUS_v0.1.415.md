# OneMate STATUS v0.1.415 (2026-12-25) — Electrical page: no grey boxes (samples E190, E191, E192)
Everything in `notes/ONEMATE_STATUS_v0.1.414.1.md` (and the earlier notes) still stands.

## Owner's rule (said again this build)
Box backgrounds are **white with a light shadow, never grey**; no stroke anywhere.

## Changed (light look, Electrical page)
- New `Modifier.whiteBox(shape)` in `WhiteLook.kt` = `whiteLift` shadow + white fill. It replaces every grey (F3F5F8 / F7F9FC / F4F5F7) box on the page.
- **E190** House load: Main current, Main breaker, Units, Bill tiles white with shadow; House settings tiles, slab rows and chips white.
- **E191** Protection devices: every device card (MCB, RCCB, RCBO, Fuse, MCCB, ELCB, SPD …) white with `whiteLift`, not the pale grey card; fact and mark rows lift on it. MCB front drawing: white body and white strips with a light shadow.
- **E192** Segmented rows (V–I/V–P, Where, Wire/Strands, Safe tabs, UPS, House settings, tolerance, Result picture): white track with shadow, the chosen part soft blue (EqSoft), no shadow on it.
- Chips white with shadow when not chosen: Live circuit breaker chips, 1-phase/3-phase and other shared `Chip`s, House chips, resistor watt chips.
- Tiles white: graph Slope/Drag, formula P line, Running cost Per hour/Per day, UPS tiles and battery boxes, Safe choices fold.
- Kept (not boxes): bar tracks, thin divider lines, the empty tick fill, the drawn wire of the Live circuit. Dark look unchanged.
- Version 0.1.415 (versionCode 597).

## Open
- #49 bar tracks / divider lines / empty tick fill: keep or change? (owner)
- #33 write the white-not-grey rule as PIN 4 in ONEMATE_DESIGN_RULES.md? (owner)
- #44 marks section for RCCB/RCBO; #16 dark-look doubles; #12 delete branch "discarded-v0.1.403-404".

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

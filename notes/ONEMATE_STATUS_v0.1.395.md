# OneMate STATUS v0.1.395 (2026-12-22)
Everything in `notes/ONEMATE_STATUS_v0.1.394.1.md` (and the v0.1.394 notes) still stands.

## What changed (light look)
- **Scan page** (`ScanScreen.kt`):
  - No scan line under the example sum (sample E126).
  - The four blue corners stand 12 dp further in at the sides and 9 dp at the top and bottom (sample E127-A); the picture sits inside them.
  - The three tip cards keep their look and now work (new `scanBrighten`, `ScanCropDialog`, `ScanLinesDialog`):
    - Good light: a grey, stronger-contrast copy of the picture is read again (always from the taken or cropped picture).
    - Crop close: a frame over the picture; drag a corner to resize, drag inside to move; Read crops and reads that part.
    - One sum at a time: the lines read from the picture in a list; a tap puts that line in the Expression box.
    - Without a picture a short message asks for a photo first; with no line read, it suggests Good light or Crop close.
- **Khata home** (sample E129; `Khata.kt` `KL.Give`): "You will give" total and dot, the Net line when you give, and the give amounts on the rows in blue 2F6FDB (was red). "You will get" stays green. Delete stays soft red.
- Version 0.1.395 (versionCode 571). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled. Check on the phone: Scan (corners, the three cards with a photo of a written sum, crop frame dragging), Khata colours.
- Open list as in v0.1.394.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

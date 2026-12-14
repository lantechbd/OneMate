# OneMate STATUS v0.1.279.5 (2026-12-14)
- Page turn: the turning place is now always the biggest number block (Basic: 7 8 9 down to 0 . = +, full width), the same for Basic, Scientific and Convert, in every direction (from his screenshot; Scientific -> Basic had turned only the small Scientific block).
- ui/PageFlip.kt: `FlipUi.basicZone` (set by `flipZone()` of Basic/Convert/one-hand keys), overlay uses the union of old zone, live zone and basicZone. ui/SciKeypad.kt: NumberRows uses `flipZone(sci = true)` so it does not set basicZone.
- Everything above that block changes at once, as before.
- Known limit: basicZone is remembered; if the key size is changed while the Scientific keypad is shown, the first turn back may use the old size.
- Not compiled or tested on a phone here. Version 0.1.279.5 (versionCode 416).

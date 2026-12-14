# OneMate STATUS v0.1.279.6 (2026-12-14)
- Fix of my wrong reading in 0.1.279.5: his screenshot shows the WHOLE Basic keypad (small keys rows and number keys), not only the number block.
- Page turn: the turning place is now exactly the whole Basic / Convert keypad (`FlipUi.basicPage`, set by `keyPage()` while Scientific is off), the same height for Basic, Scientific and Convert, in every direction. Scientific parts above that height (DEG/RAD panel top) change at once. No minimum.
- Fallback before Basic has ever been shown: union of old and new keypad places.
- Known limit: the place is remembered; a key-size change made while Scientific is shown applies from the next time Basic is shown.
- ui/PageFlip.kt only (flipZone/oldZone code of 0.1.279.4 stays but is no longer used for the place).
- Not compiled or tested on a phone here. Version 0.1.279.6 (versionCode 417).

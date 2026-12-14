# OneMate STATUS v0.1.279.7 (2026-12-14)
- Page turn back to the first way (his choice): each turn covers the whole keypad of the old and the new page together (higher top, lower bottom), full width. So Scientific, Convert and Basic each turn over their own full keypad, as before 0.1.279.4.
- ui/PageFlip.kt only: the place in `PageTurnOverlay`. basicPage / zone code stays but is not used for the place.
- The other 0.1.279.x changes stay: Basic <-> Convert turn (.1), zoom limit 1000 % (.2), board zoom off while zoomed (.3), one-finger move while zoomed (.4).
- Not compiled or tested on a phone here. Version 0.1.279.7 (versionCode 418).

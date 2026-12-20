# OneMate STATUS v0.1.316 (2026-12-19)
On top of v0.1.315 (asked by the owner on 19 December).

- Back history (`AppNav` in `ui/CalcScreen.kt`): the path holds up to 300 places (was 30). A place now also holds the keypad page (Basic, Scientific, Convert); moving from one keypad page to another (page words, chooser, swipe) is a step of the path, so Back returns to the page the user came from, step by step, then on to the one before. Phone Back and the Back of the tool pages use the same path.
- CNC page (`ui/CncHome.kt`): the live cut has On, Off and Reset chips (Reset puts the picture back at the start); Router/Laser, the animation switch, the open laser row and the four typed laser values of every row are kept after the app is closed (prefs `onemate_cnc`); a "Reset the four values of this row" button puts the row's own values back.
- Not compiled, not tested on a phone. Version 0.1.316 (versionCode 468).

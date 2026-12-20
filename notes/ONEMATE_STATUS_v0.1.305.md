# OneMate STATUS v0.1.305 (2026-12-19)
On top of v0.1.304: K-29, download on the Convert page.

- `ConvertDisplay` in `ui/KeyPages.kt`: an amber download icon (the same arrow as the header icon of the tool pages) stands left of the save icon in the box of the Convert page. It opens the real page-export sheet (`PageExportLayer`, same as Electrical, Electronics, CNC): PDF picture, PDF text, PNG, JPG, 4K tick, save to Downloads/OneMate or share. What is exported is the box only: the typed line, the last conversions and the result (the page rect is the box). No new export system was made.
- Not compiled, not tested on a phone. A blank box exports as a blank picture.
- Version 0.1.305 (versionCode 454). Two zips (Full and Lite), different only in `gradle.properties`.

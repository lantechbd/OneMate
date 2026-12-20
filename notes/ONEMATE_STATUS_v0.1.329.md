# OneMate STATUS v0.1.329 (2026-12-19)
Item 53: Recycle Bin select mode (`ui/RecycleBin.kt`).
- A "Select" pill at the top right turns into "Done"; in select mode each card has a round tick (amber with a check when picked) and a tap on the card toggles it; picked cards get a warm dark fill. "Empty" shows only outside select mode.
- A bottom panel in select mode: "Select all in this list" / "Clear all in this list" with "n of m" (only the open tab's list is counted and acted on; on the All tab that is every item), then "Restore (n)" (amber) and "Delete forever (n)" (dark red fill), both grey until something is picked.
- Delete forever (n) uses the same confirm dialog and PIN gate as before. Restore (n): items needing the picture code (customer, account) ask for one code for the whole group; other items restore at once.
- The per-card Restore / Delete forever buttons stay as they were. Select mode ends when the bin is empty.
- Not compiled, not tested on a phone. Bracket balance checked.
- Version 0.1.329 (versionCode 486).

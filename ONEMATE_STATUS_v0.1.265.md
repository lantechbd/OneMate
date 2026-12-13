# ONEMATE STATUS v0.1.265 (14 Dec 2026)

## Done in v0.1.265
- 158 part 3: Graph (Functions tab and graph view) and QR now use the standard page host (one-page scroll, scrollbar, header Export button). Files: ui/GraphScreen.kt, ui/QrScreen.kt. versionCode 394.
- QR keeps imePadding + mouseRoom through rootModifier. QrScreen.kt bracket counter shows [2,0,0] also in v0.1.264 (pre-existing, brackets inside strings).

## Not changed, with reason
- Periodic table (pinch-zoom grid; a page export would crop it) and Measure (camera/AR, several own layouts): left as they are. 158 is otherwise complete.

## Caveats
- Compose never compiled here; v0.1.258-265 unverified on phone. Graph: exporting the 3D view may show a blank area (GL surface) - check on phone.

## Open
169 Pinout, 125 (needs page list), 71, 56. Parked 9, 44, 80, 148. Waiting: phone results 258-265.

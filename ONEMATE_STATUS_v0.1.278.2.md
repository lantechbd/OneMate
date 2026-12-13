# ONEMATE STATUS v0.1.278.2 (14 Dec 2026)

Fix only. Phone screenshot (Engineering, Thread milling): the round "go to top" button sat on the bottom centre and covered the "Copy picture" button, so it could not be touched.

## Fixed
- ui/ToolChrome.kt: the go-to-top button moved to the bottom right (40 dp, 14 dp from the edge) and is hidden when the page is scrolled to its very end, so the last row of buttons (Copy text, Copy picture, Paste) is always free to touch. The scroll thumb and everything else are unchanged.
- versionCode 410.

## Caveats
Compose is not compiled here. If the button still covers something on another page, send a screenshot.

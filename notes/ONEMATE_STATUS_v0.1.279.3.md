# OneMate STATUS v0.1.279.3 (2026-12-14)
- Fix (from his screenshot, 555 page result picture board): dragging while the whole app was zoomed fought with the board's own zoom.
- Now: while the app zoom is above 100 %, the app zoom works everywhere (pinch and two-finger drag), and the own pinch of the picture board is off (ui/ZoomKit.kt pinchZoom, ui/AppZoom.kt `AppZoom.scale`, regions ignored while zoomed). At 100 %, a pinch on the board zooms only the board, as before. The board's +/- buttons still work.
- Graph, 3D graph and QR preview use detectTransformGestures: the app zoom consumes the touches first, so they stand aside; not tested on a phone.
- Version 0.1.279.3 (versionCode 414). Rest as in 0.1.279.2.

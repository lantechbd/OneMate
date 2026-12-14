# ONEMATE STATUS v0.1.279 (14 Dec 2026)

User: wants two-finger zoom on every page and every place of the app; double tap after zooming goes back to the default.

## Done in v0.1.279
- New ui/AppZoom.kt: `AppZoomHost` wraps the whole app content (MainActivity, around CalcScreen) so every page, tool, sheet and dialog inside it gets:
  - two-finger pinch zoom 100 % to 300 %, two-finger drag to move while zoomed (the content cannot leave the screen);
  - double tap while zoomed returns to 100 % (the second tap is taken by the zoom, so it does not press a key);
  - a small amber "NNN% ↺" pill at the bottom right (above the system bar) that also resets; it only shows while zoomed.
- One finger is never touched: scrolling, taps, keypad and text input work as before.
- Areas with their own zoom keep it: Graph, 3D graph, QR preview and the picture board (`Modifier.ownsPinch()` in ZoomKit.pinchZoom, Graph3D, GraphScreen, QrScreen). If both fingers start inside such an area the app zoom stays out.
- Not covered: things drawn above the app root (the on-screen mouse, the first-run guide, in-app web page host) stay at 100 %.
- Zoom is not saved; leaving the app or restarting gives 100 %.
- versionCode 411.

## Caveats
- Compose never compiled here; v0.1.258-279 unverified on phone. Two-finger zoom against the scroll gesture is the likely trouble spot; send a screenshot or a description if a page misbehaves.
- When zoomed, hit tests follow the zoomed picture (graphicsLayer), so taps land where you see them.

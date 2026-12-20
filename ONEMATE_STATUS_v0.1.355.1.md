# OneMate STATUS v0.1.355.1 (2026-12-20)
Build error fix (phone/Android Studio showed 8 errors in MainActivity.kt: awaitEachGesture, awaitFirstDown, currentEvent, position, awaitPointerEvent, getDistance, pressed).
- Cause: in v0.1.354.3 the root tap watcher called `awaitEachGesture` and `awaitFirstDown` with their full package name; these are extension functions and need an import.
- `MainActivity.kt`: imports added (`awaitEachGesture`, `awaitFirstDown`, `PointerEventPass`), calls shortened. No other change. Same pattern in `ui/NumberPad.kt` already had its imports (not in the error list).
- Not compiled here. Android Studio reported only these 8 errors for 0.1.355; if others appear, send them.
- Version 0.1.355.1 (versionCode 520). Contents otherwise = 0.1.355 (items 74, 75).

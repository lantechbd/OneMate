# OneMate STATUS v0.1.388.1 (2026-12-22)
Error fix only. Everything in `notes/ONEMATE_STATUS_v0.1.388.md` still stands.

## What changed
- Build error: the keypad colour object added in v0.1.384 was named `PadLook`, which already exists (`PadBody.kt`, the mouse pad look class). It is renamed to `NumPadLook` in `ToolPad.kt` and every user (`ToolParts.kt`, `BaseNScreen.kt`, `EquationScreen.kt`, `GenericToolScreen.kt`, `NumberPad.kt`, `ProSections.kt`). All 56 reported errors came from this one clash.
- The other new names of v0.1.384 to v0.1.388 (`InfoPill`, `InfoPillHost`, `BasicLightTopRow`, `BasicLightKey`, `WhiteLook.EqSoft` and others) were checked: each is declared once.
- Version 0.1.388.1 (versionCode 562).

## Lesson
- Before adding a new top-level name, grep the whole source for it (classes too), not only for objects.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

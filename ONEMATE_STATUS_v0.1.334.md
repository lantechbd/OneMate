# OneMate STATUS v0.1.334 (2026-12-19)
Item 40: a mouse sign in the top-right box of every tool page (`ToolHeader` in `ui/ToolParts.kt`).
- One tap takes the on-screen mouse out (the sign turns amber); the next tap puts it away. Same pad and same settings as the calculator's mouse (`MouseUi.on`, `UiSettings.noteMouseOpened`). The sign follows the chosen mouse icon (`MouseGlyph`).
- The mouse layer was already in the app root and in dialogs, so no other change was needed.
- Pages that have their own header (not `ToolHeader`) have no mouse sign yet.
- Not compiled, not tested on a phone. Bracket balance checked.
- Version 0.1.334 (versionCode 492).

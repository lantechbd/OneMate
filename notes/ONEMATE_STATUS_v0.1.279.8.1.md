# OneMate STATUS v0.1.279.8.1 (2026-12-14) - error fix of 0.1.279.8
- Bug (his screenshot, 220 % zoom on a tool page): the zoomed page was drawn over the top row, so the OneMate row was hidden. Cause: the row and the page are siblings in one Column and the later sibling is drawn on top; the zIndex(1f) was only inside the row.
- Fix in ui/CalcScreen.kt: `zIndex(1f)` on the wrapper Box of the TopRow of the tool pages, of the History/Khata/Account header and of the floating Scientific menu row. The More sheet top bar already had it.
- Rest of 0.1.279.8 unchanged (row kept still while zoomed, Account toggle, Light design F).
- Not compiled or tested on a phone here. Version 0.1.279.8.1 (versionCode 420).

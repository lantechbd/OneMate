# OneMate STATUS v0.1.423 (2026-12-26) — More keys in Mate blue, page-chooser mark black
Everything in `notes/ONEMATE_STATUS_v0.1.422.md` (and the earlier notes) still stands.

## Changed (simple light look only)
- P2: Convert page, the right-end four squares (More) in Mate blue (KeyPages.kt).
- SC1: upright Scientific, first editing row: page chooser · undo · redo · ( · ) · More (Mate blue, above backspace); the mouse key is removed (`PillRow` new param `moreLast`, KeyRows.kt; call in SciKeypad.kt).
- SH1: expanded Scientific keyboard, the page-chooser squares on the → key (corner mark and SHIFT face) in black (NumInk) with half the line: corner 2.6 -> 1.3, SHIFT face 2 -> 1 (SciFullKeys.kt `icon` / `cornerIcon` got optional `ink` and `stroke`).
- Sizes, gaps and positions unchanged. Dark look unchanged.
- Version 0.1.423 (versionCode 607).

## Waiting
- 64 Khata compact design: owner to pick K7-1 / K7-2 / K7-3, then "ফাইনাল".
- 75 Left-hand sideways Scientific: backspace stays pointing right unless the owner asks.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

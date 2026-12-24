# OneMate STATUS v0.1.402.1 (2026-12-24)
Everything in `notes/ONEMATE_STATUS_v0.1.402.md` (and the earlier notes) still stands.

## Build error fixed
- `CalcDisplay.kt` (MoreChip, line 1323): a `//` comment written in the middle of a one-line `if … else …` (v0.1.398) hid the `else` and the closing `}`, so the file lost one brace (errors: CheckPanel / holdOneSecond unresolved, "private / internal not applicable to local function", "Expecting '}'" at the end). The comment is now a `/* … */` block; nothing else changed.
- All changed lines since v0.1.392 were searched for the same mistake; this was the only one.
- Version 0.1.402.1 (versionCode 581).

## Open
- As in v0.1.402. E161 (Flux Studio light style) sample is waiting for the user's choice.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

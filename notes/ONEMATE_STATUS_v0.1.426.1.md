# OneMate STATUS v0.1.426.1 (2026-12-26) — new install showed a white answer box
Everything in `notes/ONEMATE_STATUS_v0.1.426.md` (and the earlier notes) still stands.

## Fixed
- Owner: after a fresh install the Basic page showed a white rounded box around the answer; after "Default all" it showed no box (the wanted look).
  - Cause (Theme.kt `load`): on a new install the one-time `whiteLook361` step wrote the standard box number 1, then the older one-time `cardOrder225` renumbering ran and moved 1 to 2 ("Soft card", the white box).
  - Fix: the `whiteLook361` step now also marks `cardOrder225` and `greyBoxSet` as done, so the renumbering no longer runs after it.
  - Once (`cardFix4261`): a phone whose box is 2 goes back to 1 (no box in the light look), so phones installed with the bug are corrected too.
- Version 0.1.426.1 (versionCode 613).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

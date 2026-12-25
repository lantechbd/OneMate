# OneMate STATUS v0.1.414 (2026-12-25)
Everything in `notes/ONEMATE_STATUS_v0.1.413.2.md` (and the earlier notes) still stands, the owner's rule too: **no outline round boxes, only the soft shadow**.

## What changed (light look only; the dark look is unchanged)
- **Circuit Lab path** (sample E187, `CircuitLabPanel.kt` `LabCircuitLight`, `LabWireLight`, `LabDropLight`): the blocks follow the path like a snake: row 1 left to right (Mains, Fuse, Transformer), down at the right, row 2 right to left (Bridge at the right, Capacitor, Inductor at the left), down at the left, row 3 left to right (Resistor, Relay, Lamp). Each block has its step number 1–9 in blue at its top left (no round fill). Every wire has an arrow of the way the current goes (row 2 points left, the drops point down); the running dot follows the same way. Under the wire key: the whole path in one line. No Start / End words.
- **Warning icon** (sample E188-1, `ReferenceNote.kt` `WarnInk`, `ToolParts.kt`): warning yellow #F2A900 in the light look; amber in the dark look.
- **MCB: what is written on it** (samples E188-2, E189, `ProtectionPanel.kt` `McbFaceLight`): under the MCB facts, "ON THE FRONT OF YOUR MCB": a drawing of the front (C + rating, 6000 in a box, 3 in a square, 230/400 V~ 50/60 Hz, the I ON / O OFF handle on a white box with the soft shadow, IEC/EN 60898-1, poles · 30 °C), then one white row for each mark and what it means, then "Ask the shop for: C10, 2P, 6000 (6 kA), class 3, IEC 60898-1". The rating and poles (2P / 4P for 3-phase) follow the page.
- Version 0.1.414 (versionCode 595). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled here. Check on the phone: Circuit Lab (order, arrows, numbers), the warning icon, Protection devices → MCB.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

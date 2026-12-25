# OneMate STATUS v0.1.410 (2026-12-25)
Everything in `notes/ONEMATE_STATUS_v0.1.409.md` (and the earlier notes) still stands.

## What changed (light look only; the dark look is unchanged)
- **Protection devices cards** (sample E163-C, `ProtectionPanel.kt` `Device` and `Fact`): every device (MCB, MCCB, RCCB / RCD, RCBO, fuse, ELCB, SPD, relay, isolator) sits on a white card with a soft shadow, radius 20; title 16 semibold, the tag chip, a blue chevron in a soft blue 30 dp circle. Each fact (rating, curve, breaking capacity, poles, sensitivity …) is a white tile with a soft shadow, radius 14. The "Wire for this MCB" line is a soft blue box (red box and text when the MCB is bigger than the wire of the load).
- **No doubled sections on the Electrical page** (`ElectricalHome.kt`): under House load the second list (Source and load diagram, Graph, Result picture, Safe choices, Protection devices, UPS / IPS for the house) is not shown in the light look; the same sections with the new design are above, for the live circuit. The dark look keeps both lists.
- Version 0.1.410 (versionCode 589). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled here. Check on the phone: Electrical page → Protection devices cards; the bottom of the page after House load (no second list).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

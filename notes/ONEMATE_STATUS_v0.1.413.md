# OneMate STATUS v0.1.413 (2026-12-25)
Everything in `notes/ONEMATE_STATUS_v0.1.412.md` (and the earlier notes) still stands, the owner's rule too: **no outline round boxes, only the soft shadow**.

## What changed (light look only; the dark look is unchanged)
- **From the meter to the load** (sample E180, `ProtectionPanel.kt` `ProtectChainLight`): icon boxes 36 dp (were 40) with 18 dp icons, a 4 dp gap above and below the thin joining line, 16 dp under each row, so the boxes no longer touch; name 15, note 12; the Load row is white with the soft shadow.
- **Order of the Electrical page** (owner): 1 Live circuit, 2 Source and load diagram, 3 Graph, 4 Load as a resistor, 5 Safe choices, 6 Protection devices, 7 Running cost, 8 UPS / IPS and battery, 9 House load, 10 Circuit Lab, 11 Result picture. Numbers follow the shown sections (with no load the diagram, graph and resistor are not shown and the numbers close up). `ProSections` in its numbered form uses the new order and leaves the result picture to the page; new `ProResultFold`. The export section list follows the new order (it sorts by place). The dark look keeps the old order.
- **Mouse pad** (sample E184-A, `PadBody.kt`, `MousePad.kt`, `Theme.kt`): in the light look the **Paper** pad (9) is the default until a pad colour is chosen (`UiSettings.padColorSet`, `padIndex()`); on Paper in the light look every amber is the soft Mate blue #5E8FE6 (`padBlue()`, `PadBlue`): move signs, pressed keys, wheel glow, bubble ring; the stretch key has no round fill, only the blue sign; the pointer is solid blue with no shadow. Other pads and the dark look keep the amber.
- Version 0.1.413 (versionCode 592). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled here. Check on the phone: Electrical page order and numbers, Protection devices chain, mouse pad in the light look (Settings → Mouse shows Paper chosen; choosing another pad keeps it).

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

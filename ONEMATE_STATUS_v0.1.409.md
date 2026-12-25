# OneMate STATUS v0.1.409 (2026-12-25)
Everything in `notes/ONEMATE_STATUS_v0.1.408.md` (base v0.1.397, and the earlier notes) still stands.

## What changed (light look only; the dark look is unchanged) — after the owner's six pictures
- **Circuit Lab** (E153-B, `CircuitLabPanel.kt`, every page with the Lab): OUTPUT AT THE LAMP card (V DC, good / dim / above chip, Current, Lamp W and %, Ripple); CIRCUIT · tap a block: 3 × 3 big blocks (Mains Fuse Transformer / Bridge Capacitor Inductor / Resistor Relay Lamp), chosen block soft blue with a blue edge, 2 dp wires L red / N blue before the bridge, DC + orange / DC − dark after, running dot, wire key; LOAD OF EACH PART card (green, amber above 80 %, red above 100 %).
- **Graph** (E156-1, `ComponentGraphs.kt` `OhmGraphLight`): V-I LINE OF THE LOAD with V–I / V–P switch; voltage across 0 to twice the page voltage, current (or power) up; blue line with a soft fill; ringed dot, dashed lines to both axes, dark label "V · A / W at this point"; a finger on the graph moves the point; tiles Slope = 1 ÷ R (A/V) and "Drag on the line".
- **Safe choices** (E157-A, `SafeChoicesPanel.kt` `SafeChoicesLight`): WHAT TO BUY card (Wire, MCB, Supply with "● all safe"); Wire card (Open air / Conduit, Strands / Solid, GOOD / NOT BELOW copper, VOLTAGE DROP with the length box, value, bar to 5 % and the limit mark); Fuse and MCB card (GOOD / NOT BELOW, blue line "MCB … type B · fits the … wire", amber when it does not); Split card only when the power needs it; Transformer / supply card. Aluminium, shop size, more units and the strand list are not shown in the light look (they stay in the dark look).
- **Running cost** (E158-1, `CostLight`) and **Protection devices** (E158-2, `ProtectChainLight`) as in the pictures; Where Home / Bath-outdoor / Shop (`SafeState.place`).
- **UPS / IPS and battery** (E159, `UpsLight`) as in the pictures: backup kit, setup card, backup by battery size, size / battery / charger / cable and fuse cards, UPS or IPS?.
- **House settings** (E160, `ElectricalHome.kt`, behind the ⚙ of House load): six steps as in the pictures (Supply, Demand rule, Electricity bill with slabs, Other charges, Your bill, Safety check).
- **Fold heads** (`ProFold` new `headCard` parameter, default false): Running cost, Protection devices and UPS / IPS have the head on its own white card with a blue chevron in a soft blue circle, as in pictures E158 / E159; the other folds keep the grey panel and grey chevron of v0.1.407 (pictures of the resistor, diagram, graph, safe choices).
- The house sections under House load stay as in v0.1.397 (not part of these pictures).
- Version 0.1.409 (versionCode 588). `google-services.json` inside both zips, not in GitHub.

## Not done / to check
- Not compiled here. Check on the phone: the Electrical page (Circuit Lab, House settings), the Ohm page folds.

## Switches
Full: `onemate.measure=true`, `onemate.draw=true`. Lite: both `false`. `onemate.fonts=false` in both.

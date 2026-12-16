# OneMate STATUS v0.1.282 (2026-12-16)
New colours for the 16 small keys of the Convert page (sample C2 + W2 of the user).
- Top row: left menu key violet (amber icon), "from" unit key blue, swap key cyan-teal (amber icon), "to" unit key green, right key blue (amber icon; when the field tiles are on it is amber as before).
- Unit row: six unit keys in the order blue, teal, green, lime, sand, magenta (so Length shows m blue, ft teal, in green, cm lime, mm sand, mil magenta); "/" slate.
- Bottom row: AC solid red (white text), abc violet, CE cyan, backspace solid violet (white icon). The mirror (left-hand) order has the same colours.
- Colours come from `convTone(group)` in ui/KeyPages.kt with a dark and a light variant (same groups as the Expand keyboard). Only fill and ink changed; sizes, shapes and actions are the same.
- Checked: bracket balance. Not compiled, not tested on a phone. The letters page (abc) keys are unchanged.
- Version 0.1.282 (versionCode 424).

# OneMate STATUS v0.1.282.1 (2026-12-16)
Error fix in the Expand Scientific keyboard (ui/SciFullKeys.kt).
- Bug: the Norm key is amber while Norm is the display mode, and its corner label "Fix" was amber too, so it could not be seen.
- Fix: the corner label turns dark (Ink) on an amber key. The corner label now follows the state (shows "Fix 3" while Fix is on). A key shows amber when the function it runs now (main or SHIFT one) is on.
- Same fix helps every key with an on-state (STO, ENG, Norm/Fix).
- Checked: bracket balance only. Not compiled, not tested on a phone.
- Version 0.1.282.1 (versionCode 425).

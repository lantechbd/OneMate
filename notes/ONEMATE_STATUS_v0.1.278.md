# ONEMATE STATUS v0.1.278 (14 Dec 2026)

User: "3" (serial 3: Mechanical 70, Civil 97, rest of Engineering). The list was read from the code and catalog, so no screenshots were needed.

## Done in v0.1.278
- 205 ToolKinds that had no panel now use the standard page (frame, sample numbers, step 2, Result picture, export):
  - Mechanical Advanced 70 (`mechanicalAdvancedKinds`), Civil Advanced 97 (`civilAdvancedKinds`), the 36 remaining pages of `engineeringKinds` and the 3 remaining of `engineeringExtraKinds`.
- 152 have an answer chain (`gen:me_<Object>_<fn>`, new file ui/GenMeChains.kt, labels read from the engine's own `r("...")` rows; rows with a computed label are not in the chain but stay in the answer list). 53 are on the plain frame (`gen:plain`): the engine function has under 2 fixed labels or a different shape.
- Left alone on purpose: one multi-line kind (ToolKinds2.kt line ~168) and kinds that use units / main row / signed (they have their own layout). No drawings; boxes only.
- versionCode 408.

## Caveats
- Compose never compiled here; v0.1.258-278 unverified on phone.
- Sample numbers are found by trial (1, 2, 10, 100); pages with non-blank defaults keep them. Some structural pages may give an empty answer or odd sample until real numbers are typed. Send screenshots.
- Several Civil pages build their row labels in code; their chain shows only the fixed labels.

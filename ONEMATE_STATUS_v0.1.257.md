# OneMate STATUS v0.1.257 (13 Dec 2026)

Base: v0.1.256 (commit 276ec64). versionCode 385. Compose not compiled here; bracket balance and kotlinc syntax grep clean on edited files. The user built v0.1.255/256 (screenshot shows the Export and warning icons working).

## Done
- 160: the "Default" pill left the INPUTS row. A small round-cornered Default icon (arrow circle, no outline) now sits at the right end of the step 3 "Circuit Lab" heading (SectionHead got an optional `end` slot). It restarts only the Circuit Lab (labTick keys LabEdit and LabPanel); the Voltage/Current boxes and the rest of the page are not touched. resetPage() stays in code but no button calls it.
- 161: the OneMate menu row (home, camera, ruler, history, account) always stays in place. Only the tool header block (Engineering row and Ohm/More row) slides away on scroll and floats back as a bar right under the menu row; inputs stay pinned. Same rule on the six own-layout screens. CalcScreen keeps the OneMate row inline again; ToolChrome.topPx is only used to include that row in the export picture.

## Not changed / notes
- 71, 56 need the user's description; 125 needs a concrete page list.
- Export and sliding header still missing on pages outside the box tools and the six screens (Convert, Currency, Graph, Matrix, Chemistry, Notebook, QR, Measure and so on).
- Compose not compiled; unverified on phone.

## Open
- 30, 3, 53 need phone screenshots; 71, 56 need user description; 125 big. Parked: 9, 44, 80, 148. Cancelled: 58, 73, 150, 153.
- Play Store: Data safety must list camera/ARCore; same reference-only note in Terms; have a lawyer read it.

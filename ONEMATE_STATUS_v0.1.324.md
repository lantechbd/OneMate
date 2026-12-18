# OneMate STATUS v0.1.324 (2026-12-19)
On top of v0.1.323.1. Item 14 (the rest of the CNC page), all four parts the owner chose, plus advanced parts.
- New file ui/CncExtra.kt. Changes in ui/CncMore.kt (MoreToolBody extracted; part 2 is now custom; PDF pill in part 11; online update in part 26; list + 4 advanced parts) and ui/CncHome.kt (own type card calls CncKindSection; importText skips rows already there).
- Cuts of a job (part 2): rows with a drag handle (long drag up or down reorders), name, minutes, bit; add, remove, Group the same bits; total, bit changes, saved if grouped; kept on the phone.
- Setup sheet (part 11): Save as PDF and share (A4, plain text pages, share sheet through the app file provider).
- Online update (part 26): web address (https only, 200 KB, 8 s), reads M/T/B list lines like Share my lists, adds new rows only, skips rows already there; data only. Sample file in the repo: store/cnc-data-sample.txt (to be put on a web address by the owner).
- Own machine type: a Kind of work dropdown with Waterjet, Drag knife and vinyl, Hot-wire foam, 3D printer, Pen plotter (waterjet, drag knife and hot-wire use demo rules).
- Advanced parts 29 chip thinning and removal rate, 30 thread milling, 31 holding tabs, 32 spoilboard surfacing.
- Not compiled, not tested on a phone. versionCode 480. Mouse (item 40) still not in.

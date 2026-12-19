# OneMate STATUS v0.1.338 (2026-12-19)
6 layer PCB (SVG only). 1, 2 and 4 layers and the Gerber set (1, 2, 4) were already there (v0.1.315).
- Layer button 6. Stack: L1 top signal, L2 GND plane, L3/L4 inner signal (seg layer 2 and 3), L5 +V plane, L6 bottom signal (seg layer 1). GND and +V are planes (no traces) as with four layers.
- `engine/PcbRoute.kt`: four signal layers on a six layer board; a via goes through all of them (checked free on every layer); preferred directions alternate by layer.
- `engine/PcbConn.kt`: vias and pads join all four signal layers in the joined-net check. `engine/PcbRules.kt` unchanged (same-layer trace gaps already work for any layer).
- `ui/PcbView.kt`: layer buttons 1, 2, 4, 6; "In 1" / "In 2" draw layers (switch the view to Both); inner traces purple and green; via tool finds nets on inner layers; Gerber on six layers shows a message ("not made yet") instead of wrong files.
- SVG (`engine/PcbSvg.kt`) and export sheet (`ui/PcbExport.kt`): new sections Inner signal 1 and 2 (ids 7, 8, only with six layers), included in the full picture; PNG/JPG/PDF follow the same sections.
- Tested here: engine compiled with kotlinc; router test on a 10-net board gave all nets joined with 0 rule issues for 2, 4 and 6 layers, inner layers used on 6. UI not compiled, not tested on a phone.
- Version 0.1.338 (versionCode 496).

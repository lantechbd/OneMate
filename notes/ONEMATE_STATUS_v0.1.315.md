# OneMate STATUS v0.1.315 (2026-12-19)
On top of v0.1.314: K-11 Gerber and drill files (item 13), in both Full and Lite (asked by the owner).

- `engine/PcbGerber.kt`: RS-274X Gerber (mm, 4.6) per layer: top copper GTL (2+ layers), inner planes G2 GND / G3 +V (4 layers), bottom copper GBL, solder mask GTS/GBS (pads open, vias covered), top silk GTO (part outlines only, no text), board outline GKO, Excellon drill DRL (pads 0.9 mm, vias 0.4 mm, plated, metric), README.txt. All packed in one zip.
- `ui/PcbView.kt`: "Gerber" button next to "Save SVG"; saves `OneMate_PCB_Gerber_<time>.zip` to Downloads/OneMate (share sheet on old phones); the rule check runs and a note says if problems were found. `pcbSaveFile` is the shared save helper now.
- Not done: no thermal relief on planes, no silk text, no solder paste layer. Check the files in a Gerber viewer and with the board maker's own check before ordering.
- Not compiled, not tested on a phone. Version 0.1.315 (versionCode 467).

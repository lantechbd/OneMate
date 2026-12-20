# OneMate STATUS v0.1.311 (2026-12-19)
K-10 step 2 (PCB auto-route) on top of v0.1.310.1.

- New `engine/PcbRoute.kt`: maze router on the 1.27 mm grid. Through-hole pads are copper on all layers; other nets' pads block; one layer = bottom only; two layers = top (prefers up/down) and bottom (prefers sideways), via cost 6; each net is joined pad by pad to what is already routed; three net orders are tried and the best (fewest unjoined nets) is kept. Trace 0.4 mm. With 4 layers, GND and +V are treated as inner planes and get no traces (their ratsnest is hidden). Nets that cannot be joined are listed and keep their white ratsnest lines.
- `ui/PcbView.kt`: "Auto route" and "Clear traces" buttons, trace drawing (top red, bottom blue, vias copper), view Top/Bottom/Both, status line (nets joined, vias, mm of trace). Moving a part, changing outline or layers clears the traces. Traces are not saved yet (step 3 saves them with hand routing).
- Python mirror of the router logic (`tools/route_ref.py`) ran a small 3-net sample: all joined on 1 and on 2 layers. Kotlin not compiled, not tested on a phone.
- Version 0.1.311 (versionCode 463). Two zips (Full and Lite).

## v0.1.311 (2026-12-19)
- Done: PCB step 2, auto-route.

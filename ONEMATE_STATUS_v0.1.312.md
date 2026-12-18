# OneMate STATUS v0.1.312 (2026-12-19)
K-10 step 3 (hand routing and layers) on top of v0.1.311.

- Traces and vias are now kept (own prefs, with the layout). A signature of the pads (place, net) and the outline is saved with them; when the circuit, a place or the outline has changed, the old traces are dropped when the PCB view opens. Moving or turning a part, changing outline or layers clears the traces.
- New tool row in the PCB view: Move (parts), Trace (drag from a pad or a trace; the path follows the finger on the 1.27 mm grid, one cell at a time, sideways or up/down; it stops at copper of another net; going back over the last cell takes it away), Via (tap a point of a net), Erase (tap a trace piece or via), and Draw on Top / Bottom (one layer: bottom only).
- Status line counts nets joined by copper (`engine/PcbConn.kt`: union of grid points over pads, traces, vias), vias and mm of trace; the white ratsnest stays for nets not joined yet. Auto route now fills the same list, so its result can be changed by hand.
- Layers: 1 (bottom only), 2 (top and bottom), 4 (top, bottom and two inner planes: GND and +V need no traces, their pads count as joined). 6 layers stay parked.
- Touch code now reads the newest pads (before, the part pick used the pads of the first drawing; fixed with `rememberUpdatedState`).
- Not compiled, not tested on a phone. A via is allowed only where the point is free or owned by the same net on both layers; clearance between traces is not checked yet (step 4).
- Version 0.1.312 (versionCode 464). Two zips (Full and Lite).

## v0.1.312 (2026-12-19)
- Done: PCB step 3, hand routing and layers.

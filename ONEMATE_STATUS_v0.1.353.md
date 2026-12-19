# OneMate STATUS v0.1.353 (2026-12-19)
Item 61 (way A): the real circuit diagram of the board, Electronics page.
- New card "Circuit diagram of the board" (`BoardDiagramCard` in `ui/ElectronicsBoard.kt`, placed in `BoardProCards` under the stress card). It draws the parts and wires that are on the board with the board's own symbols and blocks, cut to the space they use and fitted to the card, wires in one ink colour, junction dots, every part numbered by kind (R1, C1, D1, BT1, S1, Q1, U1 ...) with its value. Read-only; nothing can be moved there.
- `BoardGeo` got optional fit parameters (cell, ox, oy) for this; the board itself is unchanged. `BoardProCards` now also takes the wire list (one call site, updated).
- The older card on the Ohm-page extras was renamed "Source and load diagram" (the equivalent source and load) so the two are not confused.
- Not done: drag-arranged Lab blocks (way B); symbols are the board's, not a redrawn schematic standard layout.
- Tested: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.353 (versionCode 512).

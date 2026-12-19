# OneMate STATUS v0.1.332 (2026-12-19)
Item 47: wires can be grabbed and shaped (`ui/ElectronicsBoard.kt`, `engine/CircuitSolver.kt`).
- `BoardWire` got a `straight` flag (one direct, possibly slanted line). Without it a wire is an L as before; old saves load unchanged; saved as a 6th field "1" only when straight.
- With the Move tool: drag a wire piece to move it (its ends on parts stay on the pins, short stubs are added); drag a round corner dot of a free corner to pull it; double tap a wire to add a bend; tap a wire to pick it (amber handles show).
- Wire drop-down in the menu bar: Draw wire, Move wire, Add bend, Straighten, Delete wire (last three act on the picked wire).
- Solver and PCB still use only wire end points, so shapes do not change the circuit. Engine compiled with kotlinc; UI not compiled, not tested on a phone.
- Version 0.1.332 (versionCode 489).

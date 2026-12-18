# OneMate STATUS v0.1.314 (2026-12-19)
K-6.1 second part (item 8a): 555 clock and D flip-flop / counter on the Electronics board, on top of v0.1.313.

- New part "555 clock" (`BoardKind.CLOCK`, parts row): two pins, A = output, B = ground. A square wave, typed values: frequency in Hz (0.1 to 30) and high time in percent (5 to 95). While high it gives the supply voltage of the board (first battery, else 5 V) through 50 ohm. It is the output of a 555 in astable mode as a model, not the chip with its R and C; the "why?" text gives f = 1.44 / ((R1 + 2 R2) C) and points to the 555 tool.
- New part "D flip-flop" (`BoardKind.DFF`, logic row): the block of a two-input gate with pins D, CK, Q. At a rising edge of CK (0 to 1, read against half the supply) Q takes D and keeps it. Because the board is solved as steady states, Q is kept by the UI (`ffQ`, in the same pinKey text as the controller pins and the clocks) and read back by `BoardState.ffInputs`. Works from any clock: the 555 clock, a controller pin or a switch pressed by hand. Button "Reset flip-flops (Q = 0)" shows when a flip-flop is on the board.
- Counter: no separate part; built from flip-flops. Three new examples: Blinking LED (555 clock), Divide by 2 (flip-flop with NOT from Q to D), Counter (two flip-flops, CK of the second taken from Q of the first through net tags; it counts down 00, 11, 10, 01 on the two LEDs).
- The timing loop now drives controller programs and clocks together (`timedKey`). A clock pauses with the Pause button.
- Not done: set/reset inputs, Q-bar pin, JK/T types, other chips (counters as one chip, shift registers). The 555 is a clock model only. Frequencies above 30 Hz are not offered (the picture is redrawn once per change).
- PCB: both parts get footprints (clock 2 pads, flip-flop 3 pads; prefix U).
- Python mirror: none for the new paths. Checked bracket balance, every `when` over `BoardKind` that has no else (the "why?" text) got both new kinds. Not compiled, not tested on a phone.
- Version 0.1.314 (versionCode 466). Two zips (Full and Lite).

## v0.1.314 (2026-12-19)
- Done: item 8a, 555 clock and flip-flop / counter.

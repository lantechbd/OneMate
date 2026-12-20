# OneMate STATUS v0.1.358 (2026-12-20)
Items 81-84 (colours and key sizes).
- 81/82 Expand keyboard (`ui/SciFullKeys.kt`): gap between keys is the same sideways and up-down (8.4 dp, was 4.2). Row pitch stays 33.5 dp, so the keys are 25.1 dp high (was 29.3) and about 6 % narrower; the result box keeps its size (panel about 4 dp lower). All key texts, corner labels and icons about 12 % smaller.
- 83 SHIFT key: violet (as a switched-on Norm key and backspace) when off, amber when on; white text (dark) / deep violet text (light).
- 84 Scientific page, upright, small keypad (`ui/KeyRows.kt` PillRow sci=true, `ui/SciKeypad.kt` NumKey): editing keys teal, AC red, % brown, backspace violet; number keys blue (same colours as Expand, `kindFill` is now internal). Operators and = stay amber. Drawn the same in every key style. Basic page, landscape and sin/cos panel not changed.
- Not compiled here, not tested on a phone. Bracket balance 0/0 on the 3 edited files.
- Version 0.1.358 (versionCode 524).

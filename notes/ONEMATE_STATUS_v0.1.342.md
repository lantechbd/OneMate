# OneMate STATUS v0.1.342 (2026-12-19)
Ohm page sections on the Electrical and the Electronics pages (item 57).
- New `ui/ProSections.kt`: `ProFold` (a card folded until a tap), `ProSections` (Safe choices, Running cost, Protection devices, UPS / IPS and battery: the panels of the Ohm page), `LabEditPad` (bottom keypad for the number boxes of those panels), `BoardProCards` (Electronics).
- Electrical (`ui/ElectricalHome.kt`): under Live circuit the four sections follow its volts, amps, watts and resistance; under House load the Protection and UPS sections follow the max demand (cost and safe choices left out there: the page has its own bill and breaker). `LiveCircuitCard` and `HouseLoadCards` got a last parameter that hands their numbers up.
- Electronics (`ui/ElectronicsBoard.kt`): under the examples, a picked resistor shows the Ohm-page resistor panel (colour bands, market value, tolerance range, watt rating); the four sections follow the power of the supplies of the board (batteries and AC sources).
- `SafeTyping` and `BottomEdgePosition` changed from private to internal.
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone. Cards start folded.
- Version 0.1.342 (versionCode 500).

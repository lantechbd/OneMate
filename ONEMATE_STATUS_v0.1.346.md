# OneMate STATUS v0.1.346 (2026-12-19)
Item 62: what the Ohm page has and Electrical / Electronics lacked, now added (`ui/ProSections.kt`, `ui/ElectricalHome.kt`).
- `ProSections` got `extras` (default true) and `resistorCard` (default false). New folded cards, in the order of the Ohm page: Load as a resistor (colour bands, market value, watt rating; Electrical live circuit only), Circuit diagram (`SchematicPanel("resistor")`), Graph (`GraphPanel("resistor")`, V-I line), Result picture (`ResultPanel` embedded, white/black board, stamp, export, share).
- The warning above 50 V (`OverVoltBanner`) shows on every page whose supply is above 50 V.
- The "Reference only" note (`ReferenceNoteCard`) now sits under Safe choices, Protection devices and UPS / IPS on all pages, as on the Ohm page.
- House load now also has Safe choices (it had Protection and UPS only).
- Electronics: the diagram, graph and picture use the board supply (V, A, equivalent ohm, W), so they are an equivalent source-and-load, not the drawn board.
- Not done: numbered open section heads (the new pages keep folded cards), "Use in calculator" button, history record of the picture.
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.346 (versionCode 504).

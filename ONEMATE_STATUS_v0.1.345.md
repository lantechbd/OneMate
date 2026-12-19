# OneMate STATUS v0.1.345 (2026-12-19)
Item 60: import of the real values into the Circuit Lab.
- `ui/CircuitLabPanel.kt`: new `LabImport` and a parameter `imported: LabImport? = null` of `LabPanel` (before the last lambda; the one other call site in `GenericToolScreen.kt` is unchanged). A new object replaces the values of the blocks.
- Electronics (`ui/ProSections.kt`): a button "Import the values of the board" in the Circuit Lab card takes, from the first part of each kind: AC or battery volts (mains), fuse A, bridge drop, capacitor µF, inductor mH, resistor Ω, lamp V and W, and the transformer secondary (mains ÷ ratio). A line lists what was taken, or says that nothing was found. Relay contact has no value on the board, so it is not imported.
- Electrical (`ui/ElectricalHome.kt`): a button imports the load of the live circuit (Ω, and volts and watts as the lamp).
- Tested here: bracket balance 0/0 only. UI not compiled, not tested on a phone.
- Version 0.1.345 (versionCode 503).

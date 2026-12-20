# OneMate STATUS v0.1.318 (2026-12-19)
On top of v0.1.317.1, asked by the owner.
- The "New card" chip (`HistoryChainChip`, bottom left of the answer box) is not drawn any more (`ui/CalcDisplay.kt`; `HistoryChainUi.mode` stays 0 in `calc/CalcViewModel.kt`).
- A calculation continued from a result ("= then + ... =") no longer grows the earlier history card: `extendLine` is null, so every finished result with a sum sign (+ - x /) becomes its own history entry. The rule "only a worked line with a result is saved" (`saveLive`) is unchanged. The chain code stays in the file, switched off.
- Not compiled, not tested on a phone. Version 0.1.318 (versionCode 472).

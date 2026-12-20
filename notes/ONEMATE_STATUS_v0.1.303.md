# OneMate STATUS v0.1.303 (2026-12-19)
On top of v0.1.302: K-35, the owner's own CNC machines, materials and bits are kept on the phone.

- `CncStore` in `ui/CncHome.kt`: own entries are saved in the app's private preferences ("onemate_cnc") after Save and Delete, and loaded when the CNC page opens. The ready-made demo entries are not stored. The note in the editor says so.
- Not kept: the laser typed values, the typed rpm/feed boxes and the animation switch (they start from their defaults at every opening).
- Not compiled, not tested on a phone.
- Version 0.1.303 (versionCode 452). Two zips (Full and Lite), different only in `gradle.properties`.

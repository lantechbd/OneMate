# OneMate STATUS v0.1.299.1 (2026-12-19)
Error fix only, on top of v0.1.299. The owner's build (Lite) stopped with 5 Kotlin errors in `ui/ElectronicsBoard.kt`, lines 1171-1174 and 1179 ("Only safe (?.) or non-null asserted (!!.) calls are allowed on a nullable receiver of type BoardPart?" and a return type mismatch).

- Cause: in the Turn button, `var next = part` took the nullable type `BoardPart?` of the picked part. Fix: `var next: BoardPart = part` (line 1162). Nothing else changed; no design change.
- First build result ever reported since v0.1.285: it got as far as compiling `ElectronicsBoard.kt`. Other files may still hold errors the compiler had not reached; send the next error text, if any, and it goes in v0.1.299.2.
- Version 0.1.299.1 (versionCode 447). Two zips (Full and Lite), different only in `gradle.properties`.

The full list of v0.1.299 work is in `notes/ONEMATE_STATUS_v0.1.299.md`.

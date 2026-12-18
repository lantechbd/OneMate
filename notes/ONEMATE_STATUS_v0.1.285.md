# OneMate STATUS v0.1.285 (2026-12-18)
Two versions of the same code, delivered as two zips (built on top of v0.1.284 from GitHub).
- OneMate-Full-v0.1.285: `onemate.measure=true`, `onemate.draw=true`. All features (Measure, Scan / Draw handwriting). For the owner's own phone, NOT for Play Store.
- OneMate-Lite-v0.1.285: `onemate.measure=false`, `onemate.draw=false`. No Measure tool, no handwriting pad (Scan keeps only the photo scan), no ARCore, no ML Kit ink, no CAMERA and no precise-location permission (the v0.1.284 manifest split). For Play Store.
- The only difference between the two zips is gradle.properties (two lines). Same package com.lantechbd.onemate, same google-services.json, same versionCode 428. Only one of the two can be installed on a phone at a time (same package); a Play install and a side-loaded Full signed with another key cannot replace each other.
- The GitHub repo keeps the Full switches (both true). To make Lite from the repo, set both lines to false.
- Checked: switch stubs in src/measureOff and src/drawOff match the real signatures (ArMeasure, arUnsupported, DrawPart); every Features.measure / Features.draw use read. Not compiled, not tested on a phone. The Lite build has to be built and opened once on a phone: check Scan (photo only), the mode list (no Measure), Settings (no Measure group).
- Version 0.1.285 (versionCode 428).

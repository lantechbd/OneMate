# OneMate STATUS v0.1.317.1 (2026-12-19)
Change on top of v0.1.317 (owner cancelled the earlier ring decision on 19 December).
- The sideways page swipe works only on Basic, Scientific and Convert (ring Basic - Scientific - Convert - Basic). `PageFlip.kt`: the jumps to Electrical (from Convert) and CNC (from Basic) are off (`jump = null`).
- `pageSwipe` is removed from the Electrical, Electronics and CNC pages: a drag there no longer changes the page. These pages open from the four-square menu or the Back path only.
- Not compiled, not tested on a phone. Version 0.1.317.1 (versionCode 471).

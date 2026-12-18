# OneMate STATUS v0.1.304 (2026-12-19)
On top of v0.1.303: K-24.1, the rest of the CNC page (cut kinds, "Everything CNC" tiles, CNC in the swipe ring).

- Cut kinds (`ui/CncHome.kt`): a CUT card with Profile, Pocket, Drill. Profile: side (outside, inside, on line, with the path offset of half a bit), tabs count, finish pass switch (adds one trip). Pocket: width and length, rows follow the step-over, path length feeds the time; warning when the step-over is above 70 %. Drill: holes and hole depth, pecks use the depth per pass, time counts plunge moves only; warning when the peck is deeper than 1.5 bit diameters.
- Tiles: eight small tools under the page (Feed and speed, Sheet use, Cut time, Bit cost, Unit convert, Taper and angle, Hole pitch, Arc and radius from three points). A tap opens one under the tiles. They are plain formulas, nothing is saved.
- Swipe ring: Basic - Scientific - Convert - Electrical - Electronics - CNC - Basic. Basic swipe right goes to CNC (PageFlip.kt), Electronics swipe left goes to CNC, CNC swipes to Basic (left) and Electronics (right). `goPage` accepts "cnchome".
- Not kept: cut kind numbers and the tool numbers are not saved. Not compiled, not tested on a phone. Numbers are demo values.
- Version 0.1.304 (versionCode 453). Two zips (Full and Lite), different only in `gradle.properties`.

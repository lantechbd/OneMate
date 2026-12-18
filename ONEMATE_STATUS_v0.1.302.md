# OneMate STATUS v0.1.302 (2026-12-19)
On top of v0.1.301, asked by the owner: every box of the CNC page must be editable with custom typed values.

- CNC page, router shelf: "Edit" and "+ New" next to the shelf title. The editor card holds: machine (name, max rpm, max feed), material (name, chip load low and high for a 6 mm bit, depth x diameter), bit (name, diameter, flutes). Save, Cancel, Delete (own entries only). A ready-made entry is kept; changing it saves an own copy. Own entries carry a dot on the shelf and are picked like the others.
- Laser: power, speed, passes and kerf are typed boxes now; choosing another row puts that row's values back.
- Already typed before: rpm, feed, plunge, depth per pass, step-over, thickness, cut length.
- Not kept yet: own entries live while the page is open; saving them on the phone is the next step if wanted. The ready-made values are still demo values.
- Not compiled, not tested on a phone.
- Version 0.1.302 (versionCode 451). Two zips (Full and Lite), different only in `gradle.properties`.

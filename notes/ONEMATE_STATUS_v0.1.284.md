# OneMate STATUS v0.1.284 (2026-12-18)
Google Play clean-up after the full audit of v0.1.283. Nothing was deleted from the project; what conflicts with Play is switched off, renamed or corrected.

- PS-1 Permissions and privacy policy
  - `web/privacy-policy.html` (effective 18 December 2026) now tells the truth: camera permission, precise location for Measure > Walk, ML Kit, exchange rates (open.er-api.com), PubChem, API/DNS/SSL tool, Remote Config, rating card. **Upload it again to lantechbd.com/onemate/.**
  - Two manifests: `app/src/main/AndroidManifest.xml` (no CAMERA, no ACCESS_FINE_LOCATION, no ARCore) is used when `onemate.measure=false`; `app/src/measureOn/AndroidManifest.xml` (with them) when `onemate.measure=true`. Chosen in `app/build.gradle.kts`. Keep both files the same apart from the Measure lines.
- PS-2 Medical: the note "not a medical device and does not diagnose, treat, cure, or prevent any medical condition ... consult a qualified healthcare professional" is on the Medical list and now on every medical calculator page (`MedicalNoteLine`, `GenericToolScreen(medical = true)`).
- PS-3 Camera: new `ui/CameraGate.kt`. "Take photo" (Khata customer photo, Khata receipt, Scan, Measure > Photo) asks for the camera permission first when the manifest lists it; before, it failed with "No camera app found".
- PS-4 "Soon": `Catalog.SHOW_UNBUILT = false` leaves the 236 calculators that are not built yet out of every list, count and search, and hides divisions/departments with nothing working. `catalog.tsv` is unchanged; set it to `true` to see them again.
- PS-5 Names: keyboard R1 "Classic (Braun style)" is "Classic round", R2 "Solar (Casio style)" is "Solar classic". Other brand names removed from code comments.
- New `store/play-listing-en.txt`: store texts with the medical disclaimer, and the answers for the Play Console forms.
- Build switches unchanged: `onemate.measure=true`, `onemate.draw=true`, `onemate.fonts=false` (change them in `gradle.properties`).
- Checked: bracket balance and call sites only. Not compiled, not tested on a phone.
- Still to do by the owner: make the GitHub repository private; new screenshots; Play Console forms; closed test.
- Version 0.1.284 (versionCode 427).

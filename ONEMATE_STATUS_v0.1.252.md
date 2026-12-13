# OneMate STATUS v0.1.252 (13 Dec 2026)

Base: v0.1.251 (commit ee18a71). versionCode 379. Compose not compiled here; bracket balance and kotlinc syntax grep clean on edited files.

## Fixed (the v0.1.251 build failed with 9 errors in Android Studio)
- ProtectionPanel.kt 240/242 and SafeChoicesPanel.kt 346: Math.round returned Long where sf() wanted Double. Added sf(Long) and sf(Int) overloads in SafeChoicesPanel.kt.
- ResultPanel.kt PullHandle: a comma was missing after .clickable { } when the drag code was removed in v0.1.248.1 (this caused the ResultPanel errors).
- The other listed errors (ResultPanel 4, SafeChoicesPanel 3) were not shown in detail; the causes above are the ones found by reading the code. If Android Studio still reports errors, send the first lines.

## Done
- 144: round warning icon (triangle, no box, amber) on every tool page. Pages with the Ohm / More row: icon sits next to More with a small gap (ToolChips compact row). All other pages: icon sits in the ToolHeader before the icon box (ToolHeader param refIcon, false on pages that have the compact row). A tap opens the "Reference only" note (EN + BN, Got it button).
- 143: the same note as a non-foldable card under steps 7, 9 and 10 of the Ohm page (ReferenceNoteCard).
- New file ui/ReferenceNote.kt (RefNoteIcon, ReferenceNoteCard, referenceEn/referenceBn).
- Note opens as a centred dialog (sample showed a bottom sheet).

## Caveats
- The note lowers risk but is no full legal guarantee; put the same text in Terms / Privacy and have a lawyer review (not a lawyer).
- Compose not compiled here; unverified on phone.

## Open
- 30, 3, 53 need phone screenshots; 71, 56 need user description; 125 big. Parked: 9, 44, 80. Cancelled: 58, 73.
- New ask: icon next to "Ohm" name box (sample first, not built).
- Play Store: Data safety must list camera/ARCore; same note in Terms.

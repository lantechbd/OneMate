# ONEMATE STATUS v0.1.224 (versionCode 345)
Date: 11 Dec 2026. Base: v0.1.223 (GitHub lantechbd/OneMate, commit 8184db1). Built after the user's explicit order
("প্রয়োজনে আপনি বদলান, বিল্ড করেন"): put calculators that sit in an unfitting category where they belong.

## Audit
- Mode lists (assets/catalog.tsv, 946 calculators): every mode holds only its own family (M, E, EL, MC, CV, AG/AX),
  except Programmer, which also listed the five shared tools O1-O5 (Base-N, Program, Number theory, Data units, QR code).
  The same five were listed in 14 computing departments of the Engineering mode.
- "More" sheet (ui/ModeSheet.kt, toolCategories): Base-N stood under Mathematics; Number theory was in no category.
- Nothing was left without a category, so no new category was made.

## Changed
1. QR code (O5) left the Programmer list and the 14 Engineering department lists. It stays under Utilities in the More sheet.
2. Number theory (O3) moved from Basic to Advanced in Programmer ("Bits and numbers") and in the Engineering lists
   that had it in Basic; it is now also in the More sheet under Mathematics (in the place Base-N had).
3. Base-N moved from Mathematics to Programming in the More sheet (Programming: Base-N, Program).
4. Data units (O4): icon changed from the chart to the chip.
5. Test numbers updated (Version0133Test): Programmer basic 13 -> 11, total 51 -> 50. The catalog still has 946 items.

## Not done / notes
- Compose not compiled here. v0.1.222 to v0.1.224 have not been built or tested on a phone yet.
- The codes O1-O4 were kept (renumbering to P would move them to the end of the serial order and touch saved favourites).
- The audit was by family code and by the More sheet; the 946 names were not each read for topic.
- Parked: − / + buttons on counting boxes; reverse colour-code tab.
- Standing order: after every build, push to GitHub lantechbd/OneMate (main) and give the zip; the zip carries
  app/google-services.json, the repository does not.
- PIN: no code/build/zip without "ফাইনাল" or an explicit build order.

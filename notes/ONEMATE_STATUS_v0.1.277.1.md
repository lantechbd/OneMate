# ONEMATE STATUS v0.1.277.1 (14 Dec 2026)

User: "2" (serial 2 of the copy list: Electronics EL19-EL93, 68 pending pages).

## Done in v0.1.277
- All Electronics Advanced calculators in `electronicsKinds()` (70 kinds, EL19-EL90) plus EL89 Battery life (EL89 Battery life on the plain frame) and EL93 BOM total now use the standard page: frame, sample numbers, step 2 answer chain, Result picture, export.
- 65 pages have a chain of boxes (`gen:el_<Object>_<fn>`, new file ui/GenElChains.kt, generated from the engine's own row labels, so picture and answer cannot disagree). Hook in GenPanel (`chainSpec`, `GenSchematic`, chain branch).
- 6 pages stay on the plain frame (`gen:plain`) because their engine gives under 2 labelled rows or a non-standard signature: Watt and fuse (EL31), K-map 3 and K-map 4 (EL48), Seven segment (EL53), Thermistor/PT100 (EL55), Battery types (EL63).
- No drawings on these pages (no exact standard picture without risk); boxes only.
- Not touched: the 10 "Soon" pages (EL49, EL54, EL60, EL61, EL64, EL91, EL92, EL94, EL95, EL96).
- versionCode 406.

## Caveats
- Compose never compiled here; v0.1.258-277 unverified on phone.
- Sample numbers are found by trial (1, 2, 10, 100) for blank boxes; pages whose boxes start with "0" defaults keep them, so some can show an empty answer until numbers are typed. Send screenshots.

## 0.1.277.1 (fix)
- EL89 Battery life really got the plain frame only in this fix (the edit in 0.1.277 had hit the wrong line). versionCode 407.

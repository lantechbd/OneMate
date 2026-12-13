# ONEMATE STATUS v0.1.278.1 (14 Dec 2026)

Fix only. The phone build of 0.1.278 stopped with: GenPanel.kt:381 "Functions which invoke @Composable functions must be marked with the @Composable annotation".

## Fixed
- GenGraph: the local helper `waiting()` (it calls BasicText) is now `@Composable fun waiting()`. The same line has been in the code since 0.1.261; nothing else of that kind exists in GenPanel.kt or GenAdvDraw.kt.
- versionCode 409.

## Caveats
Compose is still not compiled here. If the build shows another error, send it and it is fixed as 0.1.278.2.

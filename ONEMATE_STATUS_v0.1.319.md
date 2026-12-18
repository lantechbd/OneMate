# OneMate STATUS v0.1.319 (2026-12-19)
On top of v0.1.318: item 30, the date filter of the History page (sample `OneMate-history-filter-round2.png`, owner said it is right).
- `ui/HistoryDates.kt` (new): `HistoryRange` (mode 0 all / 7 / 13 / 19 days / -1 custom, from, to) and `HistoryDateWords`, five small words in the gap between "Synced" and "Clear all" in the History row; the chosen word is amber and bold. "Custom" opens a small popup box (`HistoryDateBox`): From and To as plain fills, month with arrows, tap first day then last day, it applies at once and closes; a tap outside closes it. After a custom pick the word shows the dates.
- No stroke, frame or outline is used anywhere: only fills and colour.
- `ui/Screens.kt`: the list is filtered by `createdAt` (calendar days; "7 days" = today and the 6 days before); the empty text says "No line in these days." The filter is not kept after the page is closed.
- Days are 7 / 13 / 19 as the owner wrote them.
- Not compiled, not tested on a phone. Version 0.1.319 (versionCode 473).

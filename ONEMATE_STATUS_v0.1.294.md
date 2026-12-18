# OneMate STATUS v0.1.294 (2026-12-19)
K-12 on top of v0.1.293, as decided by the owner on 19 December. Two zips (Full and Lite), which differ only in `gradle.properties`. Fourth of the ten builds in a row.

- The ring of pages is now Basic - Scientific - Convert - Electrical - Electronics - Basic (a move to the left goes on, to the right goes back).
- `ui/PageFlip.kt`: from Convert a move to the left opens the Electrical page, from Basic a move to the right opens the Electronics board (`FlipUi.openPage`, set in `ui/CalcScreen.kt`). These two open without the turning picture, because they are full pages, not keypads. Before this build Convert went on to Basic and Basic went back to Convert.
- `ui/ElectricalHome.kt`: new `PageWords` (row of the five page words under the header of the two full pages; the open one is amber and bold) and `Modifier.pageSwipe`. Electrical: left = Electronics, right = Convert. Electronics board: left = Basic, right = Electrical; on the board itself, the row of parts and the tool row a move is theirs, so the page turns from a move over the header, the words, or the lower panel.
- `goPage` in `ui/CalcScreen.kt` opens any page of the ring by its word: the two full pages as tools (`elechome`, `elcnboard`), the three keypads by setting the keypad and `nav.home()`. Both screens have a new parameter `onPage` (one call site each).
- Calculator screen: the word of the open page (Basic, Scientific or Convert) is amber now, not white; no background behind it (`ModeWords` in `ui/KeyPages.kt`).
- Still as before: the Expand Scientific keyboard has no row of page words; it turns by its own swipe to Basic or Convert.
- Not compiled, not tested on a phone. No build since v0.1.285 has been reported back by the owner.
- Version 0.1.294 (versionCode 439).

## Earlier
- v0.1.293: examples, damage pictures. v0.1.292: ground marks, junction dots. v0.1.291: K-6 gates and controller board.
- v0.1.290: Tools panel (K-7), "why?", Probe, Flip, Pause. v0.1.289: Undo, zoom and Pan, wires follow a turn.
- v0.1.288.2: "Menu" word removed from the Expand Scientific row; only the two words over the answer box open the new pages.
- v0.1.288: Electronics board, first step. v0.1.287: Electrical page. v0.1.286: Expand swipe, Convert keys, page words.

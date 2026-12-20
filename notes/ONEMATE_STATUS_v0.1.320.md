# OneMate STATUS v0.1.320 (2026-12-19)
On top of v0.1.319.1: item 33, the CNC page as dropdowns (samples `OneMate-CNC-dropdown-round1/2`, `OneMate-CNC-type-round1`; owner said "হ্যাঁ, এখন ঠিক আছে").
- `ui/CncHome.kt`: new `CncDrop` (dropdown box, popup list kept inside the window by `CncMenuPos`), `CncMenuList`, `CncMenuFoot`, `CncFold` (folded row with a one-line summary).
- Machine type is a dropdown: Router, Laser and own types ("+ Add type", name only; an own type keeps four name/value boxes on the phone, "Delete this type"; no calculations yet, those come with K-25). Kept in prefs `typeAt`, `types`, `ct_<name>`.
- Machine, Material, Bit are three dropdowns; Edit and + New are at the foot of each list (the old shelf chips and drag-and-drop are gone from the page; the editor card is unchanged).
- Folded rows: Cut (Kind and Side are dropdowns, Side only for Profile), Live cut (the picture runs only while its row is open), Feeds and speeds (closed: AUTO switch and Spindle, Feed, Time), Everything CNC, Reference only. Open/closed state kept (`fCut`, `fLive`, `fFeeds`, `fTools`, `fRef`); all closed at first.
- No stroke anywhere on the page: the frames of the chosen job card, tool tile and red warning card are now fills.
- Help text updated (no shelf, no swipe).
- Not compiled, not tested on a phone. versionCode 475.

package com.lantechbd.onemate.data

/** One saved calculation. [createdAt] is epoch milliseconds. */
data class HistoryEntry(
    val id: String,
    val expression: String,
    val result: String,
    val createdAt: Long,
    /** Protected entries cannot be deleted until they are unlocked with the PIN. */
    val locked: Boolean = false,
    /** Place stamp ("lat;lon;CC;place") of where the calculation was made. */
    val geo: String = "",
    /** Optional label the user gave ("Rahim shop bill"). */
    val name: String = "",
    /** Labels of single numbers, one per line as "number<TAB>label" (for example "5<TAB>banana price"). */
    val notes: String = "",
    /** 0 = normal. Otherwise the time (epoch ms) it was moved to the Recycle Bin. */
    val deletedAt: Long = 0L,
    /** Only on this device: kept from a deleted account, never uploaded. */
    val archived: Boolean = false,
    /** v0.1.280: the steps of a chained calculation ("tail<TAB>result" per line, see [HistoryChain]); empty for a single calculation. */
    val steps: String = "",
)

/** Start of the expression of an entry that comes from a tool page (Equation, Matrix, Convert...) and not from the calculator keys. */
const val TOOL_MARK = "\u2699 "

/** Signed-in Google account as shown on the account page. */
data class AuthUser(
    val uid: String,
    val name: String,
    val email: String,
)

/** Longest saved calculation name. Practically unlimited (the history page shows one line and cuts the rest with "..."). */
const val NAME_MAX = 10000

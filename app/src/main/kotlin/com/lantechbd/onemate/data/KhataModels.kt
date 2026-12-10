package com.lantechbd.onemate.data

import java.math.BigDecimal

/**
 * A person the shop keeps an account for. [phone] holds all numbers, one per line;
 * [photo] is a small square JPEG (Base64) or empty.
 */
data class KhataCustomer(
    val id: String,
    val name: String,
    val phone: String,
    val createdAt: Long,
    val photo: String = "",
    /** Place stamp of where the customer was added, and where / when the last edit was made. */
    val geo: String = "",
    val editGeo: String = "",
    val editedAt: Long = 0L,
    /** 0 = normal. Otherwise the time (epoch ms) it was moved to the Recycle Bin. */
    val deletedAt: Long = 0L,
    /** Only on this device: kept from a deleted account, never uploaded. */
    val archived: Boolean = false,
) {
    val phones: List<String> get() = phone.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
}

/**
 * One ledger line. [gave] = true means goods or money were given on credit (the customer owes more);
 * false means money was received (the customer owes less). [amount] is plain decimal text.
 */
data class KhataEntry(
    val id: String,
    val customerId: String,
    val gave: Boolean,
    val amount: String,
    val item: String,
    val qty: String,
    val rate: String,
    val note: String,
    /** Day of the transaction, epoch milliseconds at local midnight. */
    val date: Long,
    val createdAt: Long,
    /** Place stamp of where the entry was added, and where / when it was last edited. */
    val geo: String = "",
    val editGeo: String = "",
    val editedAt: Long = 0L,
    /** How the amount was made (history lines, one per row: "date TAB expression TAB result"), or empty. */
    val detail: String = "",
    /** 0 = normal. Otherwise the time (epoch ms) it was moved to the Recycle Bin. */
    val deletedAt: Long = 0L,
    /** Only on this device: kept from a deleted account, never uploaded. */
    val archived: Boolean = false,
    /** Promised return date (local midnight, epoch ms), or 0 when none was given. */
    val dueDate: Long = 0L,
    /** Earlier versions of this entry after edits: one per row, "time TAB gave|got TAB amount TAB item TAB note". */
    val history: String = "",
    /** Small receipt picture (Base64 JPEG) or empty. */
    val receipt: String = "",
) {
    /** Amount with sign for balance maths: credit given is positive, money received is negative. */
    val signed: BigDecimal
        get() {
            val v = amount.toBigDecimalOrNull() ?: BigDecimal.ZERO
            return if (gave) v else v.negate()
        }
}

object KhataMath {
    /** Positive: the customer owes the shop (receivable). Negative: the shop owes the customer. */
    fun balance(entries: List<KhataEntry>): BigDecimal =
        entries.fold(BigDecimal.ZERO) { acc, e -> acc + e.signed }
}

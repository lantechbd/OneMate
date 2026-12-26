package com.lantechbd.onemate.data

/** Texts for asking a customer to pay. The app only builds the text; the person sends it from WhatsApp, SMS or any other app. */
object KhataMessages {
    /** [tone]: 0 = gentle, 1 = plain, 2 = urgent. [due] is a ready date text or empty. */
    fun reminder(tone: Int, bangla: Boolean, customer: String, amount: String, due: String, shop: String, pay: String = ""): String {
        val sign = if (shop.isBlank()) "" else "\n— $shop"
        // v0.1.430: the shop's wallet numbers, so the customer can pay straight away
        val payBlock = if (pay.isBlank()) "" else "\n\n" + (if (bangla) "টাকা পাঠাতে:" else "To pay:") + "\n" + pay
        val text = if (bangla) {
            val dueLine = if (due.isBlank()) "" else " ফেরতের তারিখ ছিল $due।"
            when (tone) {
                0 -> "আসসালামু আলাইকুম $customer। আমাদের কাছে আপনার $amount বাকি আছে।$dueLine সুবিধামতো পরিশোধ করলে খুশি হব। ধন্যবাদ।"
                2 -> "$customer, আপনার $amount বাকি অনেক দিন ধরে পড়ে আছে।$dueLine অনুগ্রহ করে আজই পরিশোধের ব্যবস্থা করুন, না পারলে জানান।"
                else -> "$customer, আপনার কাছে আমাদের $amount পাওনা আছে।$dueLine অনুগ্রহ করে পরিশোধ করুন। ধন্যবাদ।"
            }
        } else {
            val dueLine = if (due.isBlank()) "" else " The return date was $due."
            when (tone) {
                0 -> "Hello $customer, a friendly reminder that $amount is pending with us.$dueLine Please pay when convenient. Thank you."
                2 -> "$customer, your balance of $amount has been pending for a long time.$dueLine Please arrange payment today, or let us know if you cannot."
                else -> "Hello $customer, $amount is due to us.$dueLine Please make the payment. Thank you."
            }
        }
        return text + payBlock + sign
    }

    /** Digits (and a leading plus) only, as WhatsApp links need them: no spaces or dashes. */
    fun waNumber(dialable: String): String = dialable.filter { it.isDigit() }
}

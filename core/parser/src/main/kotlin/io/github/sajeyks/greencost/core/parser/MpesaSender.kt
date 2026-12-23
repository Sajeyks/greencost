package io.github.sajeyks.greencost.core.parser

/** M-Pesa confirmations arrive from the sender "MPESA" (some phones show "M-PESA"). */
object MpesaSender {
    fun matches(address: String?): Boolean =
        address != null && address.filter { it.isLetter() }.equals("MPESA", ignoreCase = true)
}

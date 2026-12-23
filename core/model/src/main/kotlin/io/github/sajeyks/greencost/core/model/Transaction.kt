package io.github.sajeyks.greencost.core.model

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * One M-Pesa event, from SMS or a statement.
 *
 * [key] is the merge key: the receipt code plus a key group, because a Fuliza message reuses the
 * receipt code of the transfer it paid for. Messages without a code are keyed by their SMS id.
 */
data class Transaction(
    val key: String,
    val receiptCode: String?,
    val kind: TransactionKind,
    val amount: Money,
    /** The cost M-Pesa stated. Null when the message states none. */
    val fee: Money?,
    val feeEstimated: Boolean = false,
    val counterparty: Counterparty? = null,
    val occurredAt: LocalDateTime,
    val balanceAfter: Money? = null,
    val sources: Set<DataSource>,
    val fuliza: FulizaDetails? = null,
    /** For reversals: the receipt code of the transaction being undone. */
    val relatedReceipt: String? = null,
    val rawText: String? = null,
    val smsId: Long? = null,
    val parserVersion: Int,
) {
    val feeOrZero: Money get() = fee ?: Money.ZERO

    companion object {
        fun keyFor(receiptCode: String?, kind: TransactionKind, smsId: Long?): String = when {
            receiptCode != null -> "$receiptCode/${kind.keyGroup}"
            smsId != null -> "sms/$smsId"
            else -> error("A transaction needs a receipt code or an SMS id")
        }
    }
}

data class Counterparty(
    val name: String? = null,
    val phone: String? = null,
    /** Till, paybill or agent number. */
    val number: String? = null,
    /** Paybill account reference. */
    val account: String? = null,
)

/** Extra facts carried by Fuliza messages. */
data class FulizaDetails(
    val accessFee: Money? = null,
    /** Total owed after this message, including charges so far. */
    val outstandingAfter: Money? = null,
    val dueDate: LocalDate? = null,
    /** For repayments: whether this cleared the debt. */
    val fullyRepaid: Boolean = false,
)

package io.github.sajeyks.greencost.core.ui

import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind

/** How a transaction is named on screen. Share cards never use this: they carry no names. */
object TransactionText {
    fun kind(kind: TransactionKind): String = when (kind) {
        TransactionKind.SEND_MONEY -> "Sent to a person"
        TransactionKind.POCHI -> "Pochi la Biashara"
        TransactionKind.BUY_GOODS -> "Till"
        TransactionKind.PAYBILL -> "Paybill"
        TransactionKind.WITHDRAW -> "Withdrawal"
        TransactionKind.AIRTIME -> "Airtime"
        TransactionKind.SAVINGS_IN -> "Into savings"
        TransactionKind.SAVINGS_OUT -> "From savings"
        TransactionKind.DEPOSIT -> "Deposit"
        TransactionKind.RECEIVED -> "Received"
        TransactionKind.REVERSAL -> "Reversal"
        TransactionKind.FULIZA_DRAW -> "Fuliza borrowed"
        TransactionKind.FULIZA_REPAY -> "Fuliza repaid"
    }

    /** "JANE WANJIKU", "KPLC PREPAID", or the kind when there's no name. */
    fun title(t: Transaction): String {
        val c = t.counterparty
        return c?.name?.takeIf { it.isNotBlank() }
            ?: c?.number?.let { "${kind(t.kind)} $it" }
            ?: kind(t.kind)
    }

    /** "Send money · KSh 1,000 · 24 Dec 2025". */
    fun meta(t: Transaction, withYear: Boolean = true): String =
        listOf(kind(t.kind), Format.ksh(t.amount), Format.date(t.occurredAt.toLocalDate(), withYear)).joinToString(" · ")

    /** "−KSh 13", "~−KSh 13" (estimated), "Free", "Not stated", or "–" where no fee applies. */
    fun fee(t: Transaction): String {
        val fee = t.fee
        return when {
            fee == null -> if (t.kind.movesMoneyOut) "Not stated" else "–"
            !fee.isPositive -> if (t.feeEstimated) "~Free" else "Free"
            else -> (if (t.feeEstimated) "~−" else "−") + Format.ksh(fee, showCents = fee.cents % 100 != 0L)
        }
    }

    /** Said wherever a single fee is explained, e.g. the transaction detail. */
    const val ESTIMATE_NOTE = "~ Estimated: this message didn't state its cost, so GreenCost used what you paid for a similar amount around then."
}

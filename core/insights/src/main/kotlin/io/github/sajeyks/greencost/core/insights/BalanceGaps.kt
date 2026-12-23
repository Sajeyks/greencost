package io.github.sajeyks.greencost.core.insights

import io.github.sajeyks.greencost.core.model.FeeCategory
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import java.time.LocalDateTime

/**
 * A stretch where the M-Pesa balance doesn't add up: something happened between [after] and
 * [before] that GreenCost has no record of (a deleted SMS, a format it can't read yet).
 *
 * [unexplained] is the balance change nobody accounts for: negative means money left unrecorded.
 */
data class BalanceGap(val after: LocalDateTime, val before: LocalDateTime, val unexplained: Money) {
    val missingOut: Boolean get() = unexplained.cents < 0
}

/**
 * Walks the transactions in time order and checks each stated balance against the one before it.
 * Steps into a message with an unknown fee, and anything near Fuliza (which moves the balance through
 * its own messages), are not judged.
 */
object BalanceGaps {
    /** Rounding in statements and small charges are not worth a prompt. */
    private const val TOLERANCE_CENTS = 100L

    private fun change(t: Transaction): Money? = when (t.kind) {
        TransactionKind.SEND_MONEY, TransactionKind.POCHI, TransactionKind.BUY_GOODS, TransactionKind.PAYBILL,
        TransactionKind.WITHDRAW, TransactionKind.AIRTIME, TransactionKind.SAVINGS_IN,
        -> if (t.fee == null || t.feeEstimated) null else -(t.amount + t.fee!!)
        TransactionKind.RECEIVED, TransactionKind.DEPOSIT, TransactionKind.SAVINGS_OUT, TransactionKind.REVERSAL,
        -> t.amount
        TransactionKind.FULIZA_DRAW, TransactionKind.FULIZA_REPAY -> null
    }

    fun find(all: List<Transaction>): List<BalanceGap> {
        val fulizaTimes = all.filter { it.kind.category == FeeCategory.FULIZA }.map { it.occurredAt }
        // A message whose fee isn't known still anchors the chain; only the step into it isn't judged.
        val pool = all.filter { it.balanceAfter != null }
            .sortedBy { it.occurredAt }
            .toMutableList()
        if (pool.size < 2) return emptyList()

        val gaps = mutableListOf<BalanceGap>()
        var prev = pool.removeAt(0)
        while (pool.isNotEmpty()) {
            // Messages in the same minute can arrive in any order: take the one that fits the chain.
            val sameTime = pool.takeWhile { it.occurredAt == pool.first().occurredAt }
            val next = sameTime.firstOrNull { fits(prev, it) } ?: sameTime.first()
            pool.remove(next)
            val delta = change(next)
            val fulizaInBetween = fulizaTimes.any { it >= prev.occurredAt.minusMinutes(2) && it <= next.occurredAt.plusMinutes(2) }
            if (delta != null && !fulizaInBetween) {
                val expected = prev.balanceAfter!! + delta
                val off = next.balanceAfter!! - expected
                if (kotlin.math.abs(off.cents) >= TOLERANCE_CENTS) gaps += BalanceGap(prev.occurredAt, next.occurredAt, off)
            }
            prev = next
        }
        return gaps
    }

    private fun fits(prev: Transaction, next: Transaction): Boolean {
        val delta = change(next) ?: return false
        return kotlin.math.abs((next.balanceAfter!! - (prev.balanceAfter!! + delta)).cents) < TOLERANCE_CENTS
    }
}

package io.github.sajeyks.greencost.core.insights

import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import java.time.Duration

/**
 * Fills in fees that old messages didn't state, from the user's own history only: the stated fee of
 * the nearest-in-time transaction of the same kind in the same amount band. No tariff table is
 * assumed, so a fee is only estimated when the user has actually paid one like it. Estimates are
 * marked [Transaction.feeEstimated] and shown with a "~".
 */
object FeeEstimator {
    /** M-Pesa charges by amount band. Only the band edges are used here, never fee amounts. */
    private val bandEdgesShillings = longArrayOf(
        49, 100, 500, 1_000, 1_500, 2_500, 3_500, 5_000, 7_500, 10_000, 15_000, 20_000, 35_000, 50_000,
    )

    /** Tariffs change; an example further away than this says little. */
    private val maxDistance: Duration = Duration.ofDays(730)

    /** Airtime has never carried a fee, so a missing one isn't a gap to fill. */
    private fun needsFee(kind: TransactionKind) = kind.movesMoneyOut && kind != TransactionKind.AIRTIME

    fun band(amount: Money): Int {
        val shillings = (amount.cents + 99) / 100
        return bandEdgesShillings.indexOfFirst { shillings <= it }.let { if (it < 0) bandEdgesShillings.size else it }
    }

    fun fill(all: List<Transaction>): List<Transaction> {
        if (all.none { it.fee == null && needsFee(it.kind) }) return all
        val examples = all
            .filter { it.fee != null && !it.feeEstimated && needsFee(it.kind) }
            .groupBy { it.kind to band(it.amount) }
            .mapValues { (_, list) -> list.sortedBy { it.occurredAt } }
        return all.map { t ->
            if (t.fee != null || !needsFee(t.kind)) return@map t
            val near = examples[t.kind to band(t.amount)]
                ?.minByOrNull { Duration.between(it.occurredAt, t.occurredAt).abs() }
                ?.takeIf { Duration.between(it.occurredAt, t.occurredAt).abs() <= maxDistance }
                ?: return@map t
            t.copy(fee = near.fee, feeEstimated = true)
        }
    }
}

package io.github.sajeyks.greencost.core.insights

import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * What Fuliza really cost. Access fees are stated in the SMS; daily charges never are, so each
 * borrowing cycle's true cost is worked out as repaid − borrowed, and daily charges as the rest.
 */
data class FulizaSummary(
    val timesUsed: Int,
    val borrowed: Money,
    val accessFees: Money,
    val dailyCharges: Money,
    val daysOwing: Int,
    val cycles: List<FulizaCycle>,
) {
    val totalCost: Money get() = accessFees + dailyCharges
    val costPer1000Borrowed: Double? get() = totalCost.per1000Of(borrowed)
    val hasEstimate: Boolean get() = cycles.any { it.open }

    companion object {
        val NONE = FulizaSummary(0, Money.ZERO, Money.ZERO, Money.ZERO, 0, emptyList())

        fun of(all: Iterable<Transaction>): FulizaSummary {
            val events = all
                .filter { it.kind == TransactionKind.FULIZA_DRAW || it.kind == TransactionKind.FULIZA_REPAY }
                .sortedBy { it.occurredAt }
            if (events.isEmpty()) return NONE
            val lastSeen = all.maxOf { it.occurredAt }.toLocalDate()

            val cycles = mutableListOf<FulizaCycle>()
            var open: Builder? = null
            for (e in events) {
                when (e.kind) {
                    TransactionKind.FULIZA_DRAW -> {
                        val b = open ?: Builder(e.occurredAt.toLocalDate()).also { open = it }
                        b.draws++
                        b.borrowed += e.amount
                        b.access += e.fuliza?.accessFee ?: e.feeOrZero
                        b.repaidAtLastDraw = b.repaid
                        b.outstandingAtLastDraw = e.fuliza?.outstandingAfter
                    }
                    TransactionKind.FULIZA_REPAY -> {
                        val b = open ?: continue // repayment for a draw from before our data starts
                        b.repaid += e.amount
                        if (e.fuliza?.fullyRepaid == true) {
                            cycles += b.close(e.occurredAt.toLocalDate())
                            open = null
                        }
                    }
                    else -> Unit
                }
            }
            open?.let { cycles += it.closeOpen(lastSeen) }

            return FulizaSummary(
                timesUsed = cycles.sumOf { it.draws },
                borrowed = cycles.fold(Money.ZERO) { a, c -> a + c.borrowed },
                accessFees = cycles.fold(Money.ZERO) { a, c -> a + c.accessFees },
                dailyCharges = cycles.fold(Money.ZERO) { a, c -> a + c.dailyCharges },
                daysOwing = cycles.sumOf { it.days },
                cycles = cycles,
            )
        }
    }

    private class Builder(val start: LocalDate) {
        var draws = 0
        var borrowed = Money.ZERO
        var access = Money.ZERO
        var repaid = Money.ZERO
        var repaidAtLastDraw = Money.ZERO
        var outstandingAtLastDraw: Money? = null

        fun close(end: LocalDate): FulizaCycle {
            val cost = maxOf(repaid - borrowed, access)
            return FulizaCycle(start, end, draws, borrowed, access, cost - access, open = false)
        }

        /** Not repaid yet: use the last stated outstanding balance, which includes charges so far. */
        fun closeOpen(asOf: LocalDate): FulizaCycle {
            val owedEver = (outstandingAtLastDraw ?: (borrowed + access)) + repaidAtLastDraw
            val cost = maxOf(owedEver - borrowed, access)
            return FulizaCycle(start, asOf, draws, borrowed, access, cost - access, open = true)
        }
    }
}

data class FulizaCycle(
    val start: LocalDate,
    val end: LocalDate,
    val draws: Int,
    val borrowed: Money,
    val accessFees: Money,
    val dailyCharges: Money,
    /** Still owing at the end of our data; cost so far is an estimate. */
    val open: Boolean,
) {
    val days: Int get() = maxOf(1, ChronoUnit.DAYS.between(start, end).toInt())
}

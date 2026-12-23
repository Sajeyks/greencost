package io.github.sajeyks.greencost.core.insights

import io.github.sajeyks.greencost.core.model.FeeCategory
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import io.github.sajeyks.greencost.core.model.sumOfMoney
import java.time.LocalDate

/** Transaction fees over a set of transactions. Fuliza is kept apart in [fuliza]. */
data class FeeSummary(
    val totalFees: Money,
    val transactionCount: Int,
    val feeBearingCount: Int,
    val moneyOut: Money,
    val byCategory: Map<FeeCategory, Money>,
    val firstDate: LocalDate?,
    val lastDate: LocalDate?,
    val fuliza: FulizaSummary,
) {
    /** Fee per KSh 1,000 moved out. Null when nothing moved out. */
    val feePer1000: Double? get() = totalFees.per1000Of(moneyOut)

    val averageFee: Money
        get() = if (feeBearingCount == 0) Money.ZERO else Money(totalFees.cents / feeBearingCount)

    /** Fees plus everything Fuliza cost. */
    val allInCost: Money get() = totalFees + fuliza.totalCost

    val isEmpty: Boolean get() = transactionCount == 0 && fuliza.timesUsed == 0

    companion object {
        fun of(all: Iterable<Transaction>): FeeSummary {
            val effective = all.withoutReversed()
            val regular = effective.filter { it.kind.category != FeeCategory.FULIZA && it.kind != TransactionKind.REVERSAL }
            val withFee = regular.filter { (it.fee ?: Money.ZERO).isPositive }
            val byCategory = withFee
                .groupBy { it.kind.category }
                .mapValues { (_, list) -> list.sumOfMoney { it.feeOrZero } }
            val dates = effective.map { it.occurredAt.toLocalDate() }
            return FeeSummary(
                totalFees = withFee.sumOfMoney { it.feeOrZero },
                transactionCount = regular.size,
                feeBearingCount = withFee.size,
                moneyOut = regular.filter { it.kind.movesMoneyOut }.sumOfMoney { it.amount },
                byCategory = byCategory,
                firstDate = dates.minOrNull(),
                lastDate = dates.maxOrNull(),
                fuliza = FulizaSummary.of(effective),
            )
        }
    }
}

/** Drops reversal rows' targets: a reversed transfer and its fee never happened. */
fun Iterable<Transaction>.withoutReversed(): List<Transaction> {
    val list = toList()
    val reversed = list.mapNotNullTo(mutableSetOf()) { if (it.kind == TransactionKind.REVERSAL) it.relatedReceipt else null }
    if (reversed.isEmpty()) return list.filter { it.kind != TransactionKind.REVERSAL }
    return list.filter {
        it.kind != TransactionKind.REVERSAL &&
            !(it.receiptCode in reversed && it.kind.category != FeeCategory.FULIZA)
    }
}

fun Iterable<Transaction>.within(range: ClosedRange<LocalDate>): List<Transaction> =
    filter { it.occurredAt.toLocalDate() in range }

package io.github.sajeyks.greencost.core.insights

import io.github.sajeyks.greencost.core.model.FeeCategory
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import io.github.sajeyks.greencost.core.model.sumOfMoney
import java.time.YearMonth

/** Fees and money out for one calendar month. */
data class MonthTotal(val month: YearMonth, val fees: Money, val moneyOut: Money) {
    val feePer1000: Double? get() = fees.per1000Of(moneyOut)
}

/** Month-by-month transaction fees, oldest first, with empty months filled in. */
fun Iterable<Transaction>.monthlyFees(): List<MonthTotal> {
    val regular = withoutReversed().filter { it.kind.category != FeeCategory.FULIZA && it.kind != TransactionKind.REVERSAL }
    if (regular.isEmpty()) return emptyList()
    val byMonth = regular.groupBy { YearMonth.from(it.occurredAt) }
    val first = byMonth.keys.min()
    val last = byMonth.keys.max()
    return generateSequence(first) { if (it < last) it.plusMonths(1) else null }
        .map { month ->
            val list = byMonth[month].orEmpty()
            MonthTotal(
                month = month,
                fees = list.sumOfMoney { it.feeOrZero },
                moneyOut = list.filter { it.kind.movesMoneyOut }.sumOfMoney { it.amount },
            )
        }
        .toList()
}

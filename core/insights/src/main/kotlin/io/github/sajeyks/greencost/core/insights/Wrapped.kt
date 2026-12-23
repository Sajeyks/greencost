package io.github.sajeyks.greencost.core.insights

import io.github.sajeyks.greencost.core.model.FeeCategory
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import io.github.sajeyks.greencost.core.model.sumOfMoney
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.Year
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** The closed, named period a Wrapped covers. See plan §9. */
sealed interface WrappedPeriod {
    data object AllTime : WrappedPeriod
    data class OfYear(val year: Int) : WrappedPeriod

    companion object {
        /** A year's Wrapped opens on 1 December of that year. */
        fun isYearUnlocked(year: Int, today: LocalDate): Boolean = !today.isBefore(LocalDate.of(year, Month.DECEMBER, 1))
    }
}

/** Everything the six stories show, computed once. Text is the UI's job; this holds numbers. */
data class WrappedReport(
    val period: WrappedPeriod,
    val range: ClosedRange<LocalDate>,
    /** A year still in progress ("so far"). */
    val inProgress: Boolean,
    val summary: FeeSummary,
    val daysCovered: Long,
    val categories: List<CategoryShare>,
    val priciestFee: Transaction?,
    val typicalMonth: TypicalMonth?,
    val peaks: List<Peak>,
) {
    val feePerDay: Money get() = summary.totalFees.dividedBy(daysCovered.coerceAtLeast(1))

    /** The category with the highest fee per KSh 1,000 moved, when there is money to compare. */
    val priciestPer1000: CategoryShare?
        get() = categories.filter { it.per1000 != null && it.moneyOut.isPositive }.maxByOrNull { it.per1000!! }

    val showFuliza: Boolean get() = summary.fuliza.timesUsed > 0

    companion object {
        /** Null when the period has no transactions. */
        fun build(all: List<Transaction>, period: WrappedPeriod, today: LocalDate): WrappedReport? {
            val effective = all.withoutReversed()
            val range = when (period) {
                WrappedPeriod.AllTime -> {
                    val first = effective.minOfOrNull { it.occurredAt.toLocalDate() } ?: return null
                    first..maxOf(first, today)
                }
                is WrappedPeriod.OfYear -> {
                    val start = LocalDate.of(period.year, 1, 1)
                    start..minOf(LocalDate.of(period.year, 12, 31), maxOf(start, today))
                }
            }
            val inRange = effective.within(range)
            val summary = FeeSummary.of(inRange)
            if (summary.isEmpty) return null
            val regular = inRange.regular()
            return WrappedReport(
                period = period,
                range = range,
                inProgress = period is WrappedPeriod.OfYear && today.year == period.year,
                summary = summary,
                daysCovered = ChronoUnit.DAYS.between(range.start, range.endInclusive) + 1,
                categories = categoryShares(regular, summary.totalFees),
                priciestFee = regular.filter { it.feeOrZero.isPositive }.maxWithOrNull(compareBy<Transaction> { it.feeOrZero }.thenBy { it.occurredAt }),
                typicalMonth = TypicalMonth.of(period, inRange, effective),
                peaks = peaks(period, regular),
            )
        }

        /** Years with any transaction, newest first. */
        fun yearsWithData(all: List<Transaction>): List<Int> =
            all.withoutReversed().mapTo(sortedSetOf(reverseOrder())) { it.occurredAt.year }.toList()
    }
}

/** One fee category's part of the total. */
data class CategoryShare(
    val category: FeeCategory,
    val fees: Money,
    /** All transactions of this kind, free ones included. */
    val count: Int,
    val moneyOut: Money,
    /** 0..1 of all transaction fees. */
    val share: Double,
) {
    val per1000: Double? get() = fees.per1000Of(moneyOut)
}

/** Story 5: the average month, its pattern, and how it changed. */
data class TypicalMonth(
    val average: Money,
    val monthsCounted: Int,
    /** All time: average by month of the year (12 bars). A year: that year's months. */
    val bars: List<MonthBar>,
    val growth: Growth?,
) {
    val highest: MonthBar? get() = bars.filter { it.hasData }.maxByOrNull { it.fees }
    val lowest: MonthBar? get() = bars.filter { it.hasData }.minByOrNull { it.fees }

    companion object {
        internal fun of(period: WrappedPeriod, inRange: List<Transaction>, everything: List<Transaction>): TypicalMonth? {
            val months = inRange.monthlyFees()
            if (months.isEmpty()) return null
            val total = months.sumOfMoney { it.fees }
            return when (period) {
                WrappedPeriod.AllTime -> TypicalMonth(
                    average = total.dividedBy(months.size.toLong()),
                    monthsCounted = months.size,
                    bars = Month.entries.map { m ->
                        val same = months.filter { it.month.month == m }
                        MonthBar(m, null, if (same.isEmpty()) Money.ZERO else same.sumOfMoney { it.fees }.dividedBy(same.size.toLong()), same.isNotEmpty())
                    },
                    growth = yearlyAverages(months).let { years ->
                        if (years.size < 2) null else Growth(years.first().first, years.first().second, years.last().first, years.last().second)
                    },
                )
                is WrappedPeriod.OfYear -> {
                    val byMonth = months.associateBy { it.month }
                    val lastMonth = months.maxOf { it.month }
                    val previous = yearlyAverages(everything.monthlyFees()).firstOrNull { it.first == period.year - 1 }
                    val thisYearAvg = total.dividedBy(months.size.toLong())
                    TypicalMonth(
                        average = thisYearAvg,
                        monthsCounted = months.size,
                        bars = Month.entries.map { m ->
                            val ym = YearMonth.of(period.year, m)
                            val row = byMonth[ym]
                            MonthBar(m, period.year, row?.fees ?: Money.ZERO, row != null && ym <= lastMonth)
                        },
                        growth = previous?.let { Growth(it.first, it.second, period.year, thisYearAvg) },
                    )
                }
            }
        }

        /** (year, average fees per month in that year), oldest first. */
        private fun yearlyAverages(months: List<MonthTotal>): List<Pair<Int, Money>> =
            months.groupBy { it.month.year }.toSortedMap().map { (year, list) ->
                year to list.sumOfMoney { it.fees }.dividedBy(list.size.toLong())
            }
    }
}

data class MonthBar(val month: Month, val year: Int?, val fees: Money, val hasData: Boolean)

/** Average fees per month in one year compared with another. */
data class Growth(val fromYear: Int, val fromAverage: Money, val toYear: Int, val toAverage: Money) {
    val isUp: Boolean get() = toAverage > fromAverage
}

/** A record-breaking stretch of time, by fees. */
data class Peak(
    val span: Span,
    /** First day of the stretch. */
    val start: LocalDate,
    val fees: Money,
    val moneyOut: Money,
    val transactions: Int,
    /** Fees by category, largest first. */
    val mix: List<Pair<FeeCategory, Money>>,
    /** How many of each kind happened, largest first. */
    val kinds: List<Pair<FeeCategory, Int>>,
) {
    enum class Span { YEAR, MONTH, WEEK, DAY }
}

private fun List<Transaction>.regular(): List<Transaction> =
    filter { it.kind.category != FeeCategory.FULIZA && it.kind != TransactionKind.REVERSAL }

internal fun categoryShares(regular: List<Transaction>, total: Money): List<CategoryShare> =
    regular.filter { it.kind.category != FeeCategory.NONE }
        .groupBy { it.kind.category }
        .map { (category, list) ->
            val fees = list.sumOfMoney { it.feeOrZero }
            CategoryShare(
                category = category,
                fees = fees,
                count = list.size,
                moneyOut = list.filter { it.kind.movesMoneyOut }.sumOfMoney { it.amount },
                share = fees.fractionOf(total),
            )
        }
        .filter { it.fees.isPositive }
        .sortedByDescending { it.fees }

private fun peaks(period: WrappedPeriod, regular: List<Transaction>): List<Peak> {
    val paid = regular.filter { it.feeOrZero.isPositive }
    if (paid.isEmpty()) return emptyList()
    val spans = when (period) {
        WrappedPeriod.AllTime -> buildList {
            if (paid.map { it.occurredAt.year }.distinct().size > 1) add(Peak.Span.YEAR)
            add(Peak.Span.MONTH)
            add(Peak.Span.DAY)
        }
        is WrappedPeriod.OfYear -> listOf(Peak.Span.MONTH, Peak.Span.WEEK, Peak.Span.DAY)
    }
    return spans.mapNotNull { span ->
        val groups = regular.groupBy { startOf(span, it.occurredAt.toLocalDate()) }
        val (start, list) = groups.maxWithOrNull(
            compareBy<Map.Entry<LocalDate, List<Transaction>>> { e -> e.value.sumOfMoney { it.feeOrZero } }.thenBy { it.key },
        ) ?: return@mapNotNull null
        val fees = list.sumOfMoney { it.feeOrZero }
        if (!fees.isPositive) return@mapNotNull null
        Peak(
            span = span,
            start = start,
            fees = fees,
            moneyOut = list.filter { it.kind.movesMoneyOut }.sumOfMoney { it.amount },
            transactions = list.size,
            mix = list.filter { it.feeOrZero.isPositive }.groupBy { it.kind.category }
                .map { (c, l) -> c to l.sumOfMoney { it.feeOrZero } }.sortedByDescending { it.second },
            kinds = list.filter { it.kind.category != FeeCategory.NONE }.groupingBy { it.kind.category }.eachCount()
                .toList().sortedByDescending { it.second },
        )
    }
}

private fun startOf(span: Peak.Span, date: LocalDate): LocalDate = when (span) {
    Peak.Span.YEAR -> Year.of(date.year).atDay(1)
    Peak.Span.MONTH -> date.withDayOfMonth(1)
    Peak.Span.WEEK -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    Peak.Span.DAY -> date
}

package io.github.sajeyks.greencost.core.insights

import io.github.sajeyks.greencost.core.model.FeeCategory
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import io.github.sajeyks.greencost.core.model.sumOfMoney
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** The dashboard's time ranges (design: 30D · 6M · 1Y · All). */
enum class DashboardRange { DAYS_30, MONTHS_6, THIS_YEAR, ALL }

/** How the "Fees by …" chart groups its bars. */
enum class Bucket { WEEK, MONTH, YEAR }

/** One bar: fees and money out for the stretch starting [start]. */
data class BarPoint(val start: LocalDate, val fees: Money, val moneyOut: Money) {
    val feePer1000: Double? get() = fees.per1000Of(moneyOut)
}

/** Everything the Insights screen shows for one range. */
data class Dashboard(
    val range: DashboardRange,
    val start: LocalDate,
    val end: LocalDate,
    /** First transaction ever (the "Tracking since" line). */
    val trackingSince: LocalDate,
    val summary: FeeSummary,
    /** The same length of time just before, for "↑ 9% vs previous 30 days". Null for All. */
    val previous: FeeSummary?,
    val allTimeFeePer1000: Double?,
    val bucket: Bucket,
    val bars: List<BarPoint>,
    val categories: List<CategoryShare>,
    val savings: Savings,
    val latestFees: List<Transaction>,
) {
    /** Change in fees against [previous], as a fraction (0.09 = up 9%). Null when there is nothing to compare. */
    val change: Double?
        get() {
            val before = previous?.totalFees ?: return null
            if (!before.isPositive) return null
            return (summary.totalFees.cents - before.cents).toDouble() / before.cents
        }

    val days: Long get() = ChronoUnit.DAYS.between(start, end) + 1

    companion object {
        fun build(all: List<Transaction>, range: DashboardRange, today: LocalDate): Dashboard? {
            val effective = all.withoutReversed()
            val first = effective.minOfOrNull { it.occurredAt.toLocalDate() } ?: return null
            val (start, previousRange) = when (range) {
                DashboardRange.DAYS_30 -> today.minusDays(29).let { it to (it.minusDays(30)..it.minusDays(1)) }
                DashboardRange.MONTHS_6 -> today.withDayOfMonth(1).minusMonths(5).let { it to (it.minusMonths(6)..it.minusDays(1)) }
                DashboardRange.THIS_YEAR -> today.withDayOfYear(1).let { it to (it.minusYears(1)..today.minusYears(1)) }
                DashboardRange.ALL -> first to null
            }
            val inRange = effective.within(start..today)
            val bucket = when (range) {
                DashboardRange.DAYS_30 -> Bucket.WEEK
                DashboardRange.MONTHS_6, DashboardRange.THIS_YEAR -> Bucket.MONTH
                DashboardRange.ALL -> Bucket.YEAR
            }
            val previous = previousRange?.let { r ->
                effective.within(r).takeIf { list -> list.isNotEmpty() && !r.start.isBefore(first.minusDays(31)) }?.let(FeeSummary::of)
            }
            val regular = inRange.filter { it.kind.category != FeeCategory.FULIZA && it.kind != TransactionKind.REVERSAL }
            val summary = FeeSummary.of(inRange)
            return Dashboard(
                range = range,
                start = start,
                end = today,
                trackingSince = first,
                summary = summary,
                previous = previous,
                allTimeFeePer1000 = FeeSummary.of(effective).feePer1000,
                bucket = bucket,
                bars = bars(regular, bucket, start, today),
                categories = categoryShares(regular, summary.totalFees),
                savings = Savings.of(regular),
                latestFees = regular.filter { it.feeOrZero.isPositive }.sortedByDescending { it.occurredAt }.take(4),
            )
        }

        private fun bars(regular: List<Transaction>, bucket: Bucket, start: LocalDate, end: LocalDate): List<BarPoint> {
            fun startOf(d: LocalDate) = when (bucket) {
                Bucket.WEEK -> d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                Bucket.MONTH -> d.withDayOfMonth(1)
                Bucket.YEAR -> d.withDayOfYear(1)
            }
            fun next(d: LocalDate) = when (bucket) {
                Bucket.WEEK -> d.plusWeeks(1)
                Bucket.MONTH -> d.plusMonths(1)
                Bucket.YEAR -> d.plusYears(1)
            }
            val groups = regular.groupBy { startOf(it.occurredAt.toLocalDate()) }
            return generateSequence(startOf(start)) { next(it).takeIf { n -> !n.isAfter(end) } }
                .map { s ->
                    val list = groups[s].orEmpty()
                    BarPoint(s, list.sumOfMoney { it.feeOrZero }, list.filter { it.kind.movesMoneyOut }.sumOfMoney { it.amount })
                }
                .toList()
        }
    }
}

/**
 * "What would have saved you money". Built only from the user's own stated fees: no tariff
 * amounts are assumed, only where M-Pesa's send-money bands start.
 */
data class Savings(
    val smallWithdrawals: SmallWithdrawals?,
    val overBand: OverBand?,
) {
    val isEmpty: Boolean get() = smallWithdrawals == null && overBand == null

    /** Withdrawals under KSh 1,000 that paid a fee; paying a till instead is free for the payer. */
    data class SmallWithdrawals(val count: Int, val fees: Money, val typicalFee: Money)

    /** Sends a little over a band edge, and what they paid above the band below. */
    data class OverBand(val count: Int, val extra: Money)

    companion object {
        /** Where send-money fee bands start (KSh). Public tariff structure; fees come from the user's SMS. */
        val SEND_BANDS = listOf(100, 500, 1_000, 1_500, 2_500, 3_500, 5_000, 7_500, 10_000, 15_000, 20_000, 35_000, 50_000)

        fun of(regular: List<Transaction>): Savings {
            val small = regular.filter { it.kind == TransactionKind.WITHDRAW && it.amount < Money.ofShillings(1_000) && it.feeOrZero.isPositive }
            val smallWithdrawals = if (small.size < 2) {
                null
            } else {
                SmallWithdrawals(small.size, small.sumOfMoney { it.feeOrZero }, mostCommon(small.map { it.feeOrZero }))
            }

            val sends = regular.filter { it.kind == TransactionKind.SEND_MONEY && it.fee != null }
            var count = 0
            var extra = Money.ZERO
            SEND_BANDS.zipWithNext().forEach { (lower, edge) ->
                val below = sends.filter { it.amount > Money.ofShillings(lower.toLong()) && it.amount <= Money.ofShillings(edge.toLong()) }
                if (below.isEmpty()) return@forEach
                val belowFee = mostCommon(below.map { it.feeOrZero })
                val slack = Money.ofShillings(maxOf(20L, edge / 20L)) // within 5% (at least KSh 20) over the edge
                sends.filter { it.amount > Money.ofShillings(edge.toLong()) && it.amount <= Money.ofShillings(edge.toLong()) + slack && it.feeOrZero > belowFee }
                    .forEach {
                        count++
                        extra += it.feeOrZero - belowFee
                    }
            }
            return Savings(smallWithdrawals, if (count == 0) null else OverBand(count, extra))
        }

        private fun mostCommon(values: List<Money>): Money =
            values.groupingBy { it }.eachCount().maxWith(compareBy<Map.Entry<Money, Int>> { it.value }.thenBy { it.key }).key
    }
}

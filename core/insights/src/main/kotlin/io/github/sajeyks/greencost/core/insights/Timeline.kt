package io.github.sajeyks.greencost.core.insights

import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.sumOfMoney
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth

/** The Timeline tab: every month of every year, plus per-year totals and all-time peaks. */
data class Timeline(
    /** Newest year first. */
    val years: List<YearRow>,
    val firstDate: LocalDate,
    val monthsWithData: Int,
    /** Four fee cut points splitting months with data into five heat levels (even steps). */
    val heatCuts: List<Money>,
    val peaks: List<Peak>,
    val averageMonth: TypicalMonth?,
) {
    /** 0 = no data, 1..5 = heat level. */
    fun heatLevel(cell: MonthCell): Int {
        if (!cell.hasData) return 0
        return 1 + heatCuts.count { cell.fees > it }
    }

    companion object {
        fun build(all: List<Transaction>, today: LocalDate): Timeline? {
            val effective = all.withoutReversed()
            val first = effective.minOfOrNull { it.occurredAt.toLocalDate() } ?: return null
            val withData = effective.mapTo(mutableSetOf()) { YearMonth.from(it.occurredAt) }
            val monthly = effective.monthlyFees().associateBy { it.month }
            val years = (today.year downTo first.year).map { year ->
                val cells = Month.entries.map { m ->
                    val ym = YearMonth.of(year, m)
                    MonthCell(ym, monthly[ym]?.fees ?: Money.ZERO, hasData = ym in withData, isFuture = ym > YearMonth.from(today))
                }
                val list = monthly.values.filter { it.month.year == year }
                YearRow(year, cells, list.sumOfMoney { it.fees }, list.sumOfMoney { it.moneyOut })
            }
            val sorted = years.flatMap { it.months }.filter { it.hasData }.map { it.fees }.sorted()
            // Even steps up to the 95th-percentile month, so one huge month doesn't wash out the rest.
            val top = sorted.getOrNull((sorted.size * 95 / 100).coerceAtMost(sorted.lastIndex))
            val cuts = if (top == null || !top.isPositive) emptyList() else (1..4).map { q -> Money(top.cents * q / 5) }
            val allTime = WrappedReport.build(all, WrappedPeriod.AllTime, today)
            return Timeline(
                years = years,
                firstDate = first,
                monthsWithData = withData.size,
                heatCuts = cuts,
                peaks = allTime?.peaks.orEmpty(),
                averageMonth = allTime?.typicalMonth,
            )
        }
    }
}

data class YearRow(val year: Int, val months: List<MonthCell>, val fees: Money, val moneyOut: Money) {
    val feePer1000: Double? get() = fees.per1000Of(moneyOut)
}

data class MonthCell(val month: YearMonth, val fees: Money, val hasData: Boolean, val isFuture: Boolean)

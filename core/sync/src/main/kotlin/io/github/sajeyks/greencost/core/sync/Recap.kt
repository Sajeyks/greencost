package io.github.sajeyks.greencost.core.sync

import io.github.sajeyks.greencost.core.insights.FeeSummary
import io.github.sajeyks.greencost.core.insights.within
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.ui.Format
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** The monthly recap notification's words. */
internal data class Recap(val title: String, val text: String) {
    companion object {
        fun of(all: List<Transaction>, month: YearMonth): Recap? {
            val now = FeeSummary.of(all.within(month.atDay(1)..month.atEndOfMonth()))
            if (now.isEmpty) return null
            val before = month.minusMonths(1).let { FeeSummary.of(all.within(it.atDay(1)..it.atEndOfMonth())) }
            val name = month.month.getDisplayName(TextStyle.FULL, Locale.US)
            val change = if (before.totalFees.isPositive) {
                val pct = ((now.totalFees.cents - before.totalFees.cents) * 100.0 / before.totalFees.cents).roundToInt()
                when {
                    pct > 0 -> " That's up $pct% on the month before."
                    pct < 0 -> " That's down ${abs(pct)}% on the month before."
                    else -> " The same as the month before."
                }
            } else {
                ""
            }
            val fuliza = if (now.fuliza.totalCost.isPositive) " Fuliza added ${Format.ksh(now.fuliza.totalCost)}." else ""
            return Recap(
                title = "$name: ${Format.ksh(now.totalFees)} in M-Pesa fees",
                text = "${Format.count(now.feeBearingCount)} of your ${Format.count(now.transactionCount)} transactions had a fee," +
                    " ${Format.per1000(now.feePer1000)} for every KSh 1,000 you sent.$change$fuliza",
            )
        }
    }
}

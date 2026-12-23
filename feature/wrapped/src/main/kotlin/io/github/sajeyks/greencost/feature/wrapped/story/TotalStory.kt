package io.github.sajeyks.greencost.feature.wrapped.story

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sajeyks.greencost.core.insights.WrappedPeriod
import io.github.sajeyks.greencost.core.insights.WrappedReport
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.ui.Format
import io.github.sajeyks.greencost.feature.wrapped.StoryStyle

/** Story 1: the total. */
@Composable
internal fun ColumnScope.TotalStory(r: WrappedReport, s: StoryStyle) {
    val s1 = r.summary
    val opener = when (val p = r.period) {
        WrappedPeriod.AllTime -> "Since **${Format.date(r.range.start)}**, M-Pesa has charged you"
        is WrappedPeriod.OfYear -> if (r.inProgress) "So far in **${p.year}**, M-Pesa has charged you" else "In **${p.year}**, M-Pesa charged you"
    }
    Lead(opener, s.text)
    BigText("KSh\n${Format.ksh(s1.totalFees).removePrefix("KSh ")}", s.text, maxSize = 84.sp, maxLines = 2)
    val perDay = r.feePerDay
    val daily = Format.ksh(perDay, showCents = perDay < Money.ofShillings(10))
    val span = when (r.period) {
        WrappedPeriod.AllTime -> " for ${Format.span(r.range.start, r.range.endInclusive)}"
        is WrappedPeriod.OfYear -> ""
    }
    Lead("in transaction fees. That is about **$daily every single day**$span.", s.text, Modifier.widthIn(max = 320.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Tile(Format.count(s1.transactionCount), "transactions", s, Modifier.weight(1f))
        Tile(Format.count(s1.feeBearingCount), "had a fee", s, Modifier.weight(1f))
        Tile(Format.ksh(s1.averageFee), "avg per fee", s, Modifier.weight(1f))
    }
}

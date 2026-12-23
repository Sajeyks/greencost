package io.github.sajeyks.greencost.feature.wrapped.story

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.sajeyks.greencost.core.designsystem.theme.DarkGcColors
import io.github.sajeyks.greencost.core.designsystem.theme.GcFonts
import io.github.sajeyks.greencost.core.insights.Peak
import io.github.sajeyks.greencost.core.insights.WrappedPeriod
import io.github.sajeyks.greencost.core.insights.WrappedReport
import io.github.sajeyks.greencost.core.ui.CategoryText
import io.github.sajeyks.greencost.core.ui.Format
import io.github.sajeyks.greencost.feature.wrapped.StoryStyle

private val Green = Color(0xFF2CB34A)
private val Muted = Color(0xFFA9B8AD)

/** Story 6: the record-breakers. Mix colours are the dark theme's categorical set (validated on ink). */
@Composable
internal fun ColumnScope.PeaksStory(r: WrappedReport, s: StoryStyle) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Your record-breakers", style = bodyStyle.copy(fontSize = 16.sp), color = s.text2)
        Text(
            "When M-Pesa took the most",
            style = TextStyle(fontFamily = GcFonts.Display, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 42.sp, letterSpacing = (-0.02).em),
            color = s.text,
        )
    }
    val withYear = r.period == WrappedPeriod.AllTime
    r.peaks.forEach { PeakCard(it, s, withYear) }
    val shown = r.peaks.flatMap { p -> p.mix.map { it.first } }.toSet()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CategoryText.charted.filter { it in shown }.forEach {
            LegendDot(CategoryText.color(it, DarkGcColors), CategoryText.short(it), Muted)
        }
    }
}

@Composable
private fun PeakCard(p: Peak, s: StoryStyle, withYear: Boolean) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(s.panel).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                when (p.span) {
                    Peak.Span.YEAR -> "PEAK YEAR"
                    Peak.Span.MONTH -> "PEAK MONTH"
                    Peak.Span.WEEK -> "PEAK WEEK"
                    Peak.Span.DAY -> "PEAK DAY"
                },
                style = eyebrowStyle,
                color = Green,
                modifier = Modifier.weight(1f),
            )
            Text("${Format.kshCompact(p.moneyOut)} moved", style = smallStyle, color = Muted)
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                when (p.span) {
                    Peak.Span.YEAR -> "${p.start.year}"
                    Peak.Span.MONTH -> Format.month(p.start, withYear)
                    Peak.Span.WEEK -> "Week of ${Format.date(p.start, withYear)}"
                    Peak.Span.DAY -> Format.weekdayDate(p.start, withYear)
                },
                style = TextStyle(fontFamily = GcFonts.Display, fontWeight = FontWeight.Bold, fontSize = 24.sp),
                color = s.text,
                modifier = Modifier.weight(1f),
            )
            Text(Format.ksh(p.fees), style = monoStyle.copy(fontSize = 18.sp), color = s.accent)
        }
        val total = p.mix.sumOf { it.second.cents }.coerceAtLeast(1).toFloat()
        Row(Modifier.fillMaxWidth().height(8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            p.mix.forEach { (category, fee) ->
                Box(
                    Modifier.weight((fee.cents / total).coerceAtLeast(0.01f)).height(8.dp).clip(RoundedCornerShape(2.dp))
                        .background(CategoryText.color(category, DarkGcColors)),
                )
            }
        }
        Text(describe(p), style = smallStyle, color = s.text2)
    }
}

/** "9 transactions in one day: 5 sends, 3 withdrawals, 1 bill." */
private fun describe(p: Peak): String {
    val n = "${Format.count(p.transactions)} ${if (p.transactions == 1) "transaction" else "transactions"}"
    val kinds = p.kinds.take(3).joinToString(", ") { (c, count) -> CategoryText.count(c, count) }
    return when (p.span) {
        Peak.Span.YEAR -> {
            val top = p.mix.firstOrNull()
            val share = top?.let { it.second.fractionOf(p.fees) }
            if (top != null && share != null) "$n. ${CategoryText.habit(top.first)} was ${Format.percent(share)} of the fees." else "$n."
        }
        Peak.Span.DAY -> if (kinds.isEmpty()) "$n in one day." else "$n in one day: $kinds."
        else -> if (kinds.isEmpty()) "$n." else "$n: $kinds."
    }
}

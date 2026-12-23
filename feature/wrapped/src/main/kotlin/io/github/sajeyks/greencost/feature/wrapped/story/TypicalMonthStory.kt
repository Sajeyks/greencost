package io.github.sajeyks.greencost.feature.wrapped.story

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sajeyks.greencost.core.insights.MonthBar
import io.github.sajeyks.greencost.core.insights.WrappedPeriod
import io.github.sajeyks.greencost.core.insights.WrappedReport
import io.github.sajeyks.greencost.core.ui.Format
import io.github.sajeyks.greencost.feature.wrapped.StoryStyle
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

private val Ink = Color(0xFF0E1A12)
private val Paper = Color(0xFFF4F5EF)
private val Muted = Color(0xFF5A6A5F)
private val CardBorder = Color(0xFFE2E5DA)
private val Green = Color(0xFF2CB34A)

/** Story 5: the typical month. */
@Composable
internal fun ColumnScope.TypicalMonthStory(r: WrappedReport, s: StoryStyle) {
    val t = r.typicalMonth ?: return
    val allTime = r.period == WrappedPeriod.AllTime
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Lead("In a typical month, M-Pesa takes", s.text)
        BigText(Format.ksh(t.average), s.text)
        Text(
            if (allTime) {
                "That’s your average over ${Format.count(t.monthsCounted)} ${if (t.monthsCounted == 1) "month" else "months"} with M-Pesa messages."
            } else {
                "That’s your average over ${t.monthsCounted} ${if (t.monthsCounted == 1) "month" else "months"} of ${(r.period as WrappedPeriod.OfYear).year}."
            },
            style = bodyStyle.copy(fontSize = 16.sp),
            color = s.text2,
        )
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(s.panel).border(BorderStroke(1.dp, CardBorder), RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                if (allTime) "Average by month of the year" else "Month by month",
                style = bodyStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                color = s.text,
                modifier = Modifier.weight(1f),
            )
            Text("KSh", style = smallStyle.copy(fontSize = 12.sp), color = Muted)
        }
        val hi = t.highest
        val lo = t.lowest
        MonthBars(t.bars, hi)
        if (hi != null && lo != null && hi != lo) {
            Text(
                bold(
                    if (allTime) {
                        "**${monthName(hi)}s cost you most**, ${Format.ksh(hi.fees)} on average. ${monthName(lo)} is your quietest at ${Format.ksh(lo.fees)}."
                    } else {
                        "**${monthName(hi)} cost you most**, ${Format.ksh(hi.fees)}. ${monthName(lo)} was your quietest at ${Format.ksh(lo.fees)}."
                    },
                ),
                style = bodyStyle.copy(fontSize = 14.sp),
                color = s.text,
            )
        }
    }
    t.growth?.let { g ->
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Ink).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                when {
                    g.toAverage == g.fromAverage -> "Your monthly fees held steady"
                    g.isUp -> if (allTime) "Your monthly fees keep growing" else "Up on last year"
                    else -> if (allTime) "Your monthly fees came down" else "Down on last year"
                },
                style = bodyStyle.copy(fontSize = 14.sp),
                color = Color(0xFFC9D4CC),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                YearFigure(Format.ksh(g.fromAverage).removePrefix("KSh "), "a month in ${g.fromYear}", Paper)
                Canvas(Modifier.size(40.dp, 16.dp)) {
                    val y = size.height / 2
                    drawLine(Green, Offset(2.dp.toPx(), y), Offset(size.width - 4.dp.toPx(), y), 2.4.dp.toPx(), StrokeCap.Round)
                    drawLine(Green, Offset(size.width - 10.dp.toPx(), 2.dp.toPx()), Offset(size.width - 4.dp.toPx(), y), 2.4.dp.toPx(), StrokeCap.Round)
                    drawLine(Green, Offset(size.width - 10.dp.toPx(), size.height - 2.dp.toPx()), Offset(size.width - 4.dp.toPx(), y), 2.4.dp.toPx(), StrokeCap.Round)
                }
                YearFigure(Format.ksh(g.toAverage).removePrefix("KSh "), "a month in ${g.toYear}", Green)
            }
        }
    }
}

@Composable
private fun YearFigure(value: String, label: String, color: Color) {
    Column {
        Text(value, style = monoStyle.copy(fontSize = 22.sp), color = color)
        Text(label, style = smallStyle.copy(fontSize = 12.sp), color = Color(0xFFA9B8AD))
    }
}

private fun monthName(m: MonthBar) = m.month.getDisplayName(DateTextStyle.FULL, Locale.US)

/** Twelve columns; the highest is drawn in ink, the rest in green. Months without data stay empty. */
@Composable
private fun MonthBars(bars: List<MonthBar>, highest: MonthBar?) {
    val max = bars.maxOfOrNull { it.fees.cents }?.takeIf { it > 0 } ?: 1L
    val description = bars.filter { it.hasData }.joinToString { "${monthName(it)} ${Format.ksh(it.fees)}" }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.fillMaxWidth().height(120.dp).semantics { contentDescription = "Fees by month: $description" }) {
            val gap = 4.dp.toPx()
            val w = (size.width - gap * 11) / 12
            val r = CornerRadius(4.dp.toPx())
            bars.forEachIndexed { i, b ->
                if (!b.hasData || !b.fees.isPositive) return@forEachIndexed
                val h = (b.fees.cents.toFloat() / max) * size.height
                val x = i * (w + gap)
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = x, top = size.height - h, right = x + w, bottom = size.height,
                            topLeftCornerRadius = r, topRightCornerRadius = r,
                            bottomLeftCornerRadius = CornerRadius.Zero, bottomRightCornerRadius = CornerRadius.Zero,
                        ),
                    )
                }
                drawPath(path, if (b == highest) Ink else Green)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            bars.forEach { b ->
                Text(
                    b.month.getDisplayName(DateTextStyle.NARROW, Locale.US),
                    style = smallStyle.copy(fontSize = 11.sp),
                    color = if (b.hasData) Muted else Muted.copy(alpha = 0.4f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}


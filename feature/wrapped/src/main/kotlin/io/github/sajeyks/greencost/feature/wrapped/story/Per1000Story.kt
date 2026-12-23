package io.github.sajeyks.greencost.feature.wrapped.story

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sajeyks.greencost.core.insights.WrappedReport
import io.github.sajeyks.greencost.core.ui.CategoryText
import io.github.sajeyks.greencost.core.ui.Format
import io.github.sajeyks.greencost.feature.wrapped.StoryStyle

private val EmptyCell = Color(0xFF2C4434)

/** Story 2: fee per KSh 1,000 moved, as 100 squares of KSh 10 each. */
@Composable
internal fun ColumnScope.Per1000Story(r: WrappedReport, s: StoryStyle) {
    val per1000 = r.summary.feePer1000 ?: return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Lead("For every **KSh 1,000** you moved out,", s.text2, Modifier)
        BigText(Format.per1000(per1000), s.accent)
        Lead("went to fees. That's **${Format.per1000AsPercent(per1000)}** of it.", s.text2)
    }
    // Sized to leave room for the rest of the story on a phone screen without scrolling.
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        HundredSquares(
            per1000.toFloat() / 10f,
            s.accent,
            "100 squares of KSh 10 each; ${Format.per1000(per1000)} of them is fees",
            Modifier.weight(1f).widthIn(max = 200.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Each square is KSh 10.", style = smallStyle, color = s.text2)
            LegendDot(EmptyCell, "Reached the other side", s.text2)
            LegendDot(s.accent, "Fees", s.text2)
        }
    }
    Panel(s) {
        ValueRow("Total moved out", Format.ksh(r.summary.moneyOut), s.text2, s.text)
        ValueRow("Total fees", Format.ksh(r.summary.totalFees), s.text2, s.accent)
        r.priciestPer1000?.takeIf { r.categories.size > 1 }?.let { top ->
            Text(
                bold("${CategoryText.habit(top.category)} cost the most, at **${Format.per1000(top.per1000)} per KSh 1,000** (${Format.per1000AsPercent(top.per1000)}).", s.text),
                style = smallStyle,
                color = s.text2,
            )
        }
    }
}

/** A 10×10 grid; the first [filled] squares (fractional) are fees. */
@Composable
private fun HundredSquares(filled: Float, fill: Color, description: String, modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(1f).semantics { contentDescription = description }) {
        val gap = 3.dp.toPx()
        val cell = (size.width - gap * 9) / 10
        val radius = CornerRadius(3.dp.toPx())
        for (i in 0 until 100) {
            val x = (i % 10) * (cell + gap)
            val y = (i / 10) * (cell + gap)
            val topLeft = Offset(x, y)
            val square = Size(cell, cell)
            drawRoundRect(EmptyCell, topLeft, square, radius)
            val part = (filled - i).coerceIn(0f, 1f)
            if (part > 0f) {
                val shape = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(topLeft, square), radius)) }
                clipPath(shape) { drawRect(fill, topLeft, Size(cell * part, cell)) }
            }
        }
    }
}

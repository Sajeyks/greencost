package io.github.sajeyks.greencost.feature.wrapped.story

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sajeyks.greencost.core.insights.WrappedReport
import io.github.sajeyks.greencost.core.ui.Format
import io.github.sajeyks.greencost.feature.wrapped.StoryStyle

private val Daily = Color(0xFF9B6BFF)

/** Story 4: Fuliza, the cost no message shows. */
@Composable
internal fun ColumnScope.FulizaStory(r: WrappedReport, s: StoryStyle) {
    val f = r.summary.fuliza
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("THE COST NO MESSAGE SHOWS YOU", style = eyebrowStyle.copy(fontSize = 13.sp), color = s.accent)
        Lead("You used Fuliza **${Format.count(f.timesUsed)} ${if (f.timesUsed == 1) "time" else "times"}**. Borrowing cost you", s.text)
        BigText(Format.ksh(f.totalCost), s.text)
    }
    Panel(s, radius = 18.dp) {
        val total = (f.accessFees.cents + f.dailyCharges.cents).coerceAtLeast(1).toFloat()
        val accessShare = f.accessFees.cents / total
        Row(
            Modifier.fillMaxWidth().height(14.dp).semantics {
                contentDescription = "Access fees ${Format.ksh(f.accessFees)}, daily charges ${Format.ksh(f.dailyCharges)}"
            },
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (accessShare > 0f) Box(Modifier.weight(accessShare).height(14.dp).clip(RoundedCornerShape(4.dp)).background(s.accent))
            if (accessShare < 1f) Box(Modifier.weight(1f - accessShare).height(14.dp).clip(RoundedCornerShape(4.dp)).background(Daily))
        }
        Key(s.accent, "Access fees · shown in the SMS", Format.ksh(f.accessFees).removePrefix("KSh "), s, bold = false)
        Key(Daily, "Daily charges · never shown", Format.ksh(f.dailyCharges).removePrefix("KSh "), s, bold = true)
        if (f.hasEstimate) {
            Text("Includes an estimate for Fuliza you haven’t repaid yet.", style = smallStyle, color = s.text2)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        f.costPer1000Borrowed?.let { Tile(Format.per1000(it), "per KSh 1,000 borrowed", s, Modifier.weight(1f)) }
        Tile("${Format.count(f.daysOwing)} ${if (f.daysOwing == 1) "day" else "days"}", "spent owing Fuliza", s, Modifier.weight(1f))
    }
    Text(
        bold("Add it to your fees and M-Pesa’s **all-in cost** was **${Format.ksh(r.summary.allInCost)}**."),
        style = bodyStyle,
        color = s.text,
    )
}

@Composable
private fun Key(color: Color, label: String, value: String, s: StoryStyle, bold: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Text(label, style = bodyStyle.copy(fontSize = 14.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal), color = s.text, modifier = Modifier.weight(1f))
        Text(value, style = monoStyle, color = s.text)
    }
}

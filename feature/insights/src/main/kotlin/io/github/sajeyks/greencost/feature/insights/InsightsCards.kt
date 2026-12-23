package io.github.sajeyks.greencost.feature.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.sajeyks.greencost.core.designsystem.component.GcCard
import io.github.sajeyks.greencost.core.designsystem.component.GcChip
import io.github.sajeyks.greencost.core.designsystem.component.GcEyebrow
import io.github.sajeyks.greencost.core.designsystem.component.GcHeroCard
import io.github.sajeyks.greencost.core.designsystem.component.GcIcons
import io.github.sajeyks.greencost.core.designsystem.component.GcSectionTitle
import io.github.sajeyks.greencost.core.designsystem.component.GcStatTile
import io.github.sajeyks.greencost.core.designsystem.component.GcTextButton
import io.github.sajeyks.greencost.core.designsystem.theme.GcDimens
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme
import io.github.sajeyks.greencost.core.insights.Bucket
import io.github.sajeyks.greencost.core.insights.CategoryShare
import io.github.sajeyks.greencost.core.insights.Dashboard
import io.github.sajeyks.greencost.core.insights.DashboardRange
import io.github.sajeyks.greencost.core.insights.FulizaSummary
import io.github.sajeyks.greencost.core.insights.Savings
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.ui.CategoryText
import io.github.sajeyks.greencost.core.ui.Format
import io.github.sajeyks.greencost.core.ui.TransactionRow
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private fun rangeName(d: Dashboard) = when (d.range) {
    DashboardRange.DAYS_30 -> "last 30 days"
    DashboardRange.MONTHS_6 -> "last 6 months"
    DashboardRange.THIS_YEAR -> "${d.end.year} so far"
    DashboardRange.ALL -> "all time"
}

private fun previousName(d: Dashboard) = when (d.range) {
    DashboardRange.DAYS_30 -> "the 30 days before"
    DashboardRange.MONTHS_6 -> "the 6 months before"
    DashboardRange.THIS_YEAR -> "this time last year"
    DashboardRange.ALL -> ""
}

@Composable
internal fun FeesHero(d: Dashboard) {
    val c = GcTheme.colors
    GcHeroCard {
        GcEyebrow("Fees paid · ${rangeName(d)}", color = c.onHero2)
        Text(Format.ksh(d.summary.totalFees), style = GcTheme.type.numberLarge, color = c.onHero)
        d.change?.let { change ->
            val pct = (abs(change) * 100).roundToInt()
            val text = when {
                pct == 0 -> "About the same as ${previousName(d)}"
                change > 0 -> "↑ $pct% more than ${previousName(d)}"
                else -> "↓ $pct% less than ${previousName(d)}"
            }
            Text(text, style = GcTheme.type.bodySmall, color = c.onHero2)
        }
        if (d.summary.fuliza.totalCost.isPositive) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.heroInset).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("All-in, with Fuliza", style = GcTheme.type.bodySmall, color = c.onHero2, modifier = Modifier.weight(1f))
                Text(Format.ksh(d.summary.allInCost), style = GcTheme.type.numberSmall, color = c.onHero)
            }
        }
    }
}

@Composable
internal fun RatioTiles(d: Dashboard) {
    val c = GcTheme.colors
    val s = d.summary
    val share = s.feePer1000?.let { "${Format.per1000AsPercent(it)} of what you sent" }
    val comparison = when {
        d.range == DashboardRange.ALL || s.feePer1000 == null || d.allTimeFeePer1000 == null -> null
        s.feePer1000!! > d.allTimeFeePer1000!! * 1.05 -> "Above your usual ${Format.per1000(d.allTimeFeePer1000)}"
        s.feePer1000!! < d.allTimeFeePer1000!! * 0.95 -> "Below your usual ${Format.per1000(d.allTimeFeePer1000)}"
        else -> "About your usual"
    }
    val note = listOfNotNull(share, comparison).joinToString("\n").ifEmpty { "fees ÷ money out × 1,000" }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GcStatTile("Fee per KSh 1,000 sent", Format.per1000(s.feePer1000), Modifier.weight(1f), supporting = note, valueColor = c.feeText)
        GcStatTile("Money moved out", Format.kshCompact(s.moneyOut), Modifier.weight(1f), supporting = "${Format.count(s.transactionCount)} transactions")
    }
}

private val weekLabel = DateTimeFormatter.ofPattern("d MMM", Locale.US)
private val monthShort = DateTimeFormatter.ofPattern("MMM", Locale.US)
private val monthFull = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)

@Composable
internal fun FeesChart(d: Dashboard) {
    val c = GcTheme.colors
    val bars = d.bars
    if (bars.isEmpty()) return
    // Default to the latest bar; reset when the range (and so the bars) change.
    var selected by rememberSaveable(d.range, bars.size) { mutableIntStateOf(bars.lastIndex) }
    val pick = bars[selected.coerceIn(0, bars.lastIndex)]
    val top = bars.maxOf { it.fees.cents }.coerceAtLeast(1)
    val unit = when (d.bucket) {
        Bucket.WEEK -> "week"
        Bucket.MONTH -> "month"
        Bucket.YEAR -> "year"
    }
    fun name(i: Int): String = bars[i].start.let { s ->
        when (d.bucket) {
            Bucket.WEEK -> "Week of ${s.format(weekLabel)}"
            Bucket.MONTH -> s.format(monthFull)
            Bucket.YEAR -> "${s.year}"
        }
    }
    fun short(i: Int): String = bars[i].start.let { s ->
        when (d.bucket) {
            Bucket.WEEK -> s.format(weekLabel)
            Bucket.MONTH -> if (bars.size > 6) s.format(monthShort).take(1) else s.format(monthShort)
            Bucket.YEAR -> if (bars.size > 6) "’${s.year % 100}" else "${s.year}"
        }
    }

    GcCard {
        GcSectionTitle("Fees by $unit", note = if (bars.size > 1) "Tap a bar" else null)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name(selected), style = GcTheme.type.bodySmall, color = c.text2, modifier = Modifier.weight(1f))
            Text(
                Format.ksh(pick.fees) + (pick.feePer1000?.let { " · ${Format.per1000(it)} per 1,000" } ?: ""),
                style = GcTheme.type.numberSmall,
                color = c.text,
            )
        }
        Row(Modifier.fillMaxWidth().height(140.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            bars.forEachIndexed { i, b ->
                val isOn = i == selected
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(selected = isOn, role = Role.Tab, onClick = { selected = i })
                        .semantics { contentDescription = "${name(i)}: ${Format.ksh(b.fees)} in fees" },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    val fraction = (b.fees.cents.toFloat() / top).coerceIn(0f, 1f)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(fraction.coerceAtLeast(0.02f))
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(if (isOn) c.fee else c.fee.copy(alpha = 0.35f)),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            bars.indices.forEach { i ->
                Text(
                    short(i),
                    style = GcTheme.type.caption.copy(fontSize = GcTheme.type.caption.fontSize * 0.85f),
                    color = if (i == selected) c.text else c.text2,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

/** A stacked bar of fee shares, coloured by category (fixed colours), with a legend that names each. */
@Composable
internal fun WhereFeesCameFrom(categories: List<CategoryShare>) {
    val c = GcTheme.colors
    val shown = categories.filter { it.share > 0 }
    GcCard {
        GcSectionTitle("Where the fees came from")
        Row(
            Modifier
                .fillMaxWidth()
                .height(16.dp)
                .clip(RoundedCornerShape(6.dp))
                .semantics { contentDescription = shown.joinToString { "${CategoryText.label(it.category)} ${Format.percent(it.share)}" } },
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            shown.forEach { share ->
                Box(Modifier.weight(share.share.toFloat().coerceAtLeast(0.01f)).fillMaxHeight().background(CategoryText.color(share.category, c)))
            }
        }
        shown.forEach { share ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(CategoryText.color(share.category, c)))
                Text(CategoryText.habit(share.category), style = GcTheme.type.bodySmall, color = c.text, modifier = Modifier.weight(1f))
                Text(
                    Format.percent(share.share) + (share.per1000?.let { " · ${Format.per1000(it)}/1,000" } ?: ""),
                    style = GcTheme.type.numberSmall,
                    color = c.text2,
                )
            }
        }
    }
}

@Composable
internal fun FulizaCard(f: FulizaSummary) {
    val c = GcTheme.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(GcDimens.radiusCard)).background(c.feeTint).padding(GcDimens.cardPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Fuliza (borrowing)", style = GcTheme.type.heading, color = c.onFeeTint, modifier = Modifier.weight(1f))
            Text("${Format.count(f.timesUsed)} ${if (f.timesUsed == 1) "time" else "times"}", style = GcTheme.type.caption, color = c.onFeeTint)
        }
        Text(Format.ksh(f.totalCost), style = GcTheme.type.number, color = c.onFeeTint)
        val total = f.totalCost.cents.coerceAtLeast(1)
        Row(
            Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp))
                .semantics { contentDescription = "Access fees ${Format.ksh(f.accessFees)}, daily charges ${Format.ksh(f.dailyCharges)}" },
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (f.accessFees.isPositive) Box(Modifier.weight(f.accessFees.cents.toFloat() / total).fillMaxHeight().background(c.fee))
            if (f.dailyCharges.isPositive) Box(Modifier.weight(f.dailyCharges.cents.toFloat() / total).fillMaxHeight().background(c.fee.copy(alpha = 0.45f)))
        }
        LegendRow(c.fee, "Access fees", Format.ksh(f.accessFees), c.onFeeTint)
        LegendRow(c.fee.copy(alpha = 0.45f), "Daily charges", Format.ksh(f.dailyCharges), c.onFeeTint)
        if (f.hasEstimate) GcChip("Includes an estimate for unpaid Fuliza", container = c.surface, content = c.onFeeTint)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniTile(Format.per1000(f.costPer1000Borrowed), "per KSh 1,000 borrowed", Modifier.weight(1f))
            MiniTile("${Format.count(f.daysOwing)} ${if (f.daysOwing == 1) "day" else "days"}", "spent owing", Modifier.weight(1f))
        }
        Text(
            "Daily charges never appear in an SMS. GreenCost works them out from what you repaid against what you borrowed.",
            style = GcTheme.type.caption,
            color = c.onFeeTint,
        )
    }
}

@Composable
private fun LegendRow(color: Color, label: String, value: String, text: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Text(label, style = GcTheme.type.bodySmall, color = text, modifier = Modifier.weight(1f))
        Text(value, style = GcTheme.type.numberSmall, color = text)
    }
}

@Composable
private fun MiniTile(value: String, label: String, modifier: Modifier) {
    val c = GcTheme.colors
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(c.surface).padding(10.dp)) {
        Text(value, style = GcTheme.type.numberSmall, color = c.text)
        Text(label, style = GcTheme.type.caption, color = c.text2)
    }
}

@Composable
internal fun SavingsCard(s: Savings) {
    val c = GcTheme.colors
    GcCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(GcIcons.Bulb, contentDescription = null, tint = c.greenText)
            GcSectionTitle("What would have saved you money")
        }
        val bold = SpanStyle(fontWeight = FontWeight.SemiBold, color = c.text)
        s.smallWithdrawals?.let { w ->
            Text(
                buildAnnotatedString {
                    append("You made ")
                    withStyle(bold) { append("${Format.count(w.count)} withdrawals under KSh 1,000") }
                    append(", usually ${Format.ksh(w.typicalFee)} each. Paying by till instead is free for you: that’s ")
                    withStyle(bold) { append(Format.ksh(w.fees)) }
                    append(" you could have kept.")
                },
                style = GcTheme.type.bodySmall,
                color = c.text2,
            )
        }
        s.overBand?.let { o ->
            Text(
                buildAnnotatedString {
                    withStyle(bold) { append("${Format.count(o.count)} ${if (o.count == 1) "transfer" else "transfers"}") }
                    append(" landed just over a fee band (like KSh 1,010 instead of 1,000). That cost ")
                    withStyle(bold) { append(Format.ksh(o.extra)) }
                    append(" extra.")
                },
                style = GcTheme.type.bodySmall,
                color = c.text2,
            )
        }
    }
}

@Composable
internal fun LatestFees(latest: List<Transaction>, onSeeAll: () -> Unit) {
    GcCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GcSectionTitle("Latest fees", Modifier.weight(1f))
            GcTextButton("See all", onClick = onSeeAll)
        }
        latest.forEach { TransactionRow(it) }
    }
}

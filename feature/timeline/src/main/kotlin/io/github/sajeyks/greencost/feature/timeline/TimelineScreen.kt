package io.github.sajeyks.greencost.feature.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sajeyks.greencost.core.designsystem.component.GcCard
import io.github.sajeyks.greencost.core.designsystem.component.GcHeader
import io.github.sajeyks.greencost.core.designsystem.component.GcIcons
import io.github.sajeyks.greencost.core.designsystem.component.GcPrimaryButton
import io.github.sajeyks.greencost.core.designsystem.component.GcScreen
import io.github.sajeyks.greencost.core.designsystem.component.GcSecondaryButton
import io.github.sajeyks.greencost.core.designsystem.component.GcSectionTitle
import io.github.sajeyks.greencost.core.designsystem.theme.GcDimens
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme
import io.github.sajeyks.greencost.core.insights.BalanceGap
import io.github.sajeyks.greencost.core.insights.MonthCell
import io.github.sajeyks.greencost.core.insights.Peak
import io.github.sajeyks.greencost.core.insights.Timeline
import io.github.sajeyks.greencost.core.insights.WrappedPeriod
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.ui.Format
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun TimelineScreen(
    onOpenMonth: (YearMonth) -> Unit,
    onPlayWrapped: (WrappedPeriod) -> Unit,
    onPickYear: () -> Unit,
    onAddStatement: () -> Unit,
    viewModel: TimelineViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
    GcScreen {
        when (val s = state) {
            TimelineUiState.Loading -> GcHeader("Timeline")
            TimelineUiState.Empty -> {
                GcHeader("Timeline")
                Text("Your months appear here once GreenCost has found M-Pesa transactions.", style = GcTheme.type.body, color = GcTheme.colors.text2)
            }
            is TimelineUiState.Ready -> {
                val t = s.timeline
                val years = t.years.size
                GcHeader(
                    "Timeline",
                    eyebrow = "${years} ${if (years == 1) "year" else "years"} · ${Format.count(t.monthsWithData)} ${if (t.monthsWithData == 1) "month" else "months"} with fees",
                )
                Heatmap(t, onOpenMonth)
                YearTable(t)
                Peaks(t, s.latestWrapped, onPlayWrapped, onPickYear)
                if (s.gaps.isNotEmpty()) BalanceCheck(s.gaps, onAddStatement)
                // Room to scroll the last card clear of the floating button.
                Spacer(Modifier.height(64.dp))
            }
        }
    }
    if (state is TimelineUiState.Ready) {
        AddStatementButton(onAddStatement, Modifier.align(Alignment.BottomEnd).safeDrawingPadding().padding(16.dp))
    }
    }
}

/** Always in reach: older years come from PDF statements. */
@Composable
private fun AddStatementButton(onClick: () -> Unit, modifier: Modifier) {
    val c = GcTheme.colors
    Row(
        modifier
            .shadow(6.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(c.green)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 16.dp, end = 20.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(GcIcons.Plus, contentDescription = null, tint = c.onGreen, modifier = Modifier.size(20.dp))
        Text("Add statement", style = GcTheme.type.button, color = c.onGreen)
    }
}

private val monthShort = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)

@Composable
private fun Heatmap(t: Timeline, onOpenMonth: (YearMonth) -> Unit) {
    val c = GcTheme.colors
    GcCard {
        GcSectionTitle("Monthly fees, every year", note = if (c.isDark) "Brighter = more" else "Darker = more")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Spacer(Modifier.width(YEAR_LABEL))
            "JFMAMJJASOND".forEach {
                Text("$it", style = GcTheme.type.caption, color = c.text2, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        t.years.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${row.year}", style = GcTheme.type.numberSmall, color = c.text2, modifier = Modifier.width(YEAR_LABEL))
                row.months.forEach { cell -> Cell(t, cell, Modifier.weight(1f)) { onOpenMonth(cell.month) } }
            }
        }
        Legend(t)
    }
}

private val YEAR_LABEL = 40.dp

@Composable
private fun Cell(t: Timeline, cell: MonthCell, modifier: Modifier, onClick: () -> Unit) {
    val c = GcTheme.colors
    val level = t.heatLevel(cell)
    val shape = RoundedCornerShape(4.dp)
    val label = cell.month.format(monthShort) + when {
        cell.isFuture -> ": not yet"
        !cell.hasData -> ": no messages"
        else -> ": ${Format.ksh(cell.fees)} in fees"
    }
    Box(
        modifier
            .aspectRatio(1f)
            .clip(shape)
            .then(
                when {
                    cell.isFuture -> Modifier.border(1.dp, c.border, shape)
                    level == 0 -> Modifier.background(c.surface2).hatch(c.border)
                    else -> Modifier.background(c.heat[(level - 1).coerceIn(0, c.heat.lastIndex)])
                },
            )
            .then(if (cell.hasData) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics { contentDescription = label },
    )
}

/** Diagonal lines for months with no messages, so "no data" never reads as "no fees". */
private fun Modifier.hatch(color: Color) = drawBehind {
    val step = size.minDimension / 3
    var x = -size.height
    while (x < size.width) {
        drawLine(color, Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = 1.dp.toPx())
        x += step
    }
}

@Composable
private fun Legend(t: Timeline) {
    val c = GcTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(t.heatCuts.firstOrNull()?.let { Format.ksh(it) } ?: "Less", style = GcTheme.type.caption, color = c.text2)
        c.heat.forEach { Box(Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)).background(it)) }
        Text(t.heatCuts.lastOrNull()?.let { Format.ksh(it) + "+" } ?: "More", style = GcTheme.type.caption, color = c.text2)
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)).background(c.surface2).hatch(c.border))
        Text("no data", style = GcTheme.type.caption, color = c.text2)
    }
}

@Composable
private fun YearTable(t: Timeline) {
    val c = GcTheme.colors
    val top = t.years.maxOf { it.fees.cents }.coerceAtLeast(1)
    GcCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Year", style = GcTheme.type.caption, color = c.text2, modifier = Modifier.width(YEAR_LABEL + 8.dp))
            Text("Fees", style = GcTheme.type.caption, color = c.text2, modifier = Modifier.weight(1f))
            Text("KSh", style = GcTheme.type.caption, color = c.text2, textAlign = TextAlign.End, modifier = Modifier.width(76.dp))
            Text("per 1,000", style = GcTheme.type.caption, color = c.text2, textAlign = TextAlign.End, modifier = Modifier.width(72.dp))
        }
        t.years.forEach { y ->
            Row(
                Modifier.semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${y.year}", style = GcTheme.type.numberSmall, color = c.text, modifier = Modifier.width(YEAR_LABEL + 8.dp))
                Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(c.surface2)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth((y.fees.cents.toFloat() / top).coerceIn(0f, 1f)).clip(RoundedCornerShape(5.dp)).background(c.fee))
                }
                Text(Format.ksh(y.fees).removePrefix("KSh "), style = GcTheme.type.numberSmall, color = c.text, textAlign = TextAlign.End, modifier = Modifier.width(76.dp))
                Text(y.feePer1000?.let { Format.per1000(it).removePrefix("KSh ") } ?: "–", style = GcTheme.type.numberSmall, color = c.text2, textAlign = TextAlign.End, modifier = Modifier.width(72.dp))
            }
        }
    }
}

@Composable
private fun Peaks(t: Timeline, latestWrapped: Int?, onPlayWrapped: (WrappedPeriod) -> Unit, onPickYear: () -> Unit) {
    if (t.peaks.isEmpty() && t.averageMonth == null) return
    val c = GcTheme.colors
    GcCard {
        GcSectionTitle("Your peaks", note = "KSh fees · moved")
        t.peaks.forEach { p ->
            PeakRow(
                p.span.name,
                when (p.span) {
                    Peak.Span.YEAR -> "${p.start.year}"
                    Peak.Span.MONTH -> Format.monthYear(p.start)
                    Peak.Span.WEEK -> "Week of ${Format.date(p.start)}"
                    Peak.Span.DAY -> Format.date(p.start)
                },
                Format.ksh(p.fees).removePrefix("KSh "),
                Format.kshCompact(p.moneyOut).removePrefix("KSh "),
            )
        }
        t.averageMonth?.let { PeakRow("AVG MONTH", "all time", Format.ksh(it.average).removePrefix("KSh "), null) }
        Spacer(Modifier.height(4.dp))
        if (latestWrapped != null) {
            GcPrimaryButton("Play $latestWrapped Wrapped", onClick = { onPlayWrapped(WrappedPeriod.OfYear(latestWrapped)) })
            GcSecondaryButton("Pick another year", onClick = onPickYear)
        } else {
            GcPrimaryButton("Play my Wrapped", onClick = { onPlayWrapped(WrappedPeriod.AllTime) })
        }
    }
}

@Composable
private fun PeakRow(span: String, label: String, fees: String, moved: String?) {
    val c = GcTheme.colors
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Text(span, style = GcTheme.type.label, color = c.text2, modifier = Modifier.width(92.dp))
        Text(label, style = GcTheme.type.bodySmall, color = c.text, modifier = Modifier.weight(1f))
        Text(fees, style = GcTheme.type.numberSmall, color = c.feeText)
        if (moved != null) Text(" · $moved", style = GcTheme.type.numberSmall, color = c.text2)
    }
}

/** Where the balance doesn't add up: records are missing, and a statement for those dates fills them. */
@Composable
private fun BalanceCheck(gaps: List<BalanceGap>, onAddStatement: () -> Unit) {
    val c = GcTheme.colors
    GcCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column {
                Text(
                    if (gaps.size == 1) "1 stretch is missing records" else "${gaps.size} stretches are missing records",
                    style = GcTheme.type.heading,
                    color = c.text,
                    modifier = Modifier.semantics { heading() },
                )
                Text("Your M-Pesa balance doesn't add up here.", style = GcTheme.type.caption, color = c.text2)
            }
            gaps.take(3).forEach { gap ->
                val from = gap.after.toLocalDate()
                val to = gap.before.toLocalDate()
                val span = if (from == to) Format.date(to) else "${Format.date(from, withYear = from.year != to.year)} – ${Format.date(to)}"
                val amount = Format.ksh(Money(kotlin.math.abs(gap.unexplained.cents)))
                Column(Modifier.semantics(mergeDescendants = true) {}) {
                    Text(span, style = GcTheme.type.bodySmall, color = c.text)
                    Text(
                        if (gap.missingOut) "$amount went out with no record" else "$amount came in with no record",
                        style = GcTheme.type.caption,
                        color = c.text2,
                    )
                }
            }
            if (gaps.size > 3) Text("and ${gaps.size - 3} more", style = GcTheme.type.caption, color = c.text2)
            Text(
                "A message may have been deleted, or GreenCost can't read it yet. A PDF statement covering these dates fills them in, fees included.",
                style = GcTheme.type.caption,
                color = c.text2,
            )
            GcSecondaryButton("Add a statement", onClick = onAddStatement, modifier = Modifier.fillMaxWidth())
        }
    }
}

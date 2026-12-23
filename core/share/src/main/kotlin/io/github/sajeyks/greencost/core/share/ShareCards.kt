package io.github.sajeyks.greencost.core.share

import io.github.sajeyks.greencost.core.insights.Dashboard
import io.github.sajeyks.greencost.core.insights.DashboardRange
import io.github.sajeyks.greencost.core.insights.MonthBar
import io.github.sajeyks.greencost.core.insights.Peak
import io.github.sajeyks.greencost.core.insights.WrappedPeriod
import io.github.sajeyks.greencost.core.insights.WrappedReport
import io.github.sajeyks.greencost.core.insights.WrappedStory
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.ui.CategoryText
import io.github.sajeyks.greencost.core.ui.Format
import java.time.format.TextStyle
import java.util.Locale

/**
 * Turns reports into share cards: the only place card wording lives. Every headline + sub
 * reads as one sentence, because together they also make the caption.
 */
object ShareCards {
    private const val WRAPPED_TITLE = "Share your Wrapped"

    fun forStory(r: WrappedReport, story: WrappedStory): ShareCard {
        val s = r.summary
        val period = periodLabel(r)
        val eyebrow = "My M-Pesa fees · $period"
        val id = "wrapped-${(r.period as? WrappedPeriod.OfYear)?.year ?: "all"}-${story.name.lowercase()}"
        val since = when (val p = r.period) {
            WrappedPeriod.AllTime -> "since ${r.range.start.year}"
            is WrappedPeriod.OfYear -> if (r.inProgress) "so far in ${p.year}" else "in ${p.year}"
        }
        val perSent = s.feePer1000?.let { CardStat(Masked(Format.per1000(it)), "fee per KSh 1,000 sent") }
        val top = r.categories.firstOrNull()
        val topShare = top?.let { CardStat(Masked(Format.percent(it.share)), "from ${habit(it.category)}") }
        val monthBars = heights(r.typicalMonth?.bars?.map { it.fees }.orEmpty())

        fun card(headline: Masked, sub: Masked, stats: List<CardStat>, bars: List<Float> = emptyList()) =
            ShareCard(id, CardTone.GREEN, eyebrow, headline, sub, bars, stats, WRAPPED_TITLE)

        return when (story) {
            WrappedStory.TOTAL -> card(
                headline = Masked(Format.ksh(s.totalFees), ratioHeadline(s.feePer1000)),
                sub = Masked(
                    "paid in M-Pesa fees $since. About ${Format.ksh(r.feePerDay)} a day.",
                    "of everything I sent $since went to M-Pesa fees.",
                ),
                stats = listOfNotNull(perSent, topShare),
                bars = monthBars,
            )

            WrappedStory.PER_1000 -> {
                val priciest = r.priciestPer1000
                card(
                    headline = Masked(Format.per1000(s.feePer1000)),
                    sub = Masked("of every KSh 1,000 I sent $since went to M-Pesa fees. That's ${Format.per1000AsPercent(s.feePer1000)}."),
                    stats = listOfNotNull(
                        priciest?.per1000?.let { CardStat(Masked(Format.per1000(it)), "per 1,000 on ${habit(priciest.category)}") },
                        CardStat(Masked(Format.kshCompact(s.moneyOut), Format.count(s.transactionCount)), "moved out", "transactions"),
                    ),
                )
            }

            WrappedStory.CATEGORIES -> {
                val second = r.categories.getOrNull(1)
                card(
                    headline = Masked(top?.let { Format.percent(it.share) } ?: "–"),
                    sub = Masked("of my M-Pesa fees $since came from ${top?.let { habit(it.category) } ?: "transfers"}."),
                    stats = listOfNotNull(
                        second?.let { CardStat(Masked(Format.percent(it.share)), "from ${habit(it.category)}") },
                        top?.let { CardStat(Masked(Format.count(it.count)), "${CategoryText.short(it.category).lowercase()} fees paid") },
                    ),
                    bars = normalise(r.categories.map { it.share.toFloat() }),
                )
            }

            WrappedStory.FULIZA -> {
                val f = s.fuliza
                ShareCard(
                    id = id,
                    tone = CardTone.VIOLET,
                    eyebrow = "My Fuliza · $period",
                    headline = Masked(Format.ksh(f.totalCost), f.costPer1000Borrowed?.let { Format.per1000(it) } ?: "Fuliza"),
                    sub = Masked(
                        "is what Fuliza cost me $since, on top of M-Pesa fees.",
                        "is what every KSh 1,000 borrowed on Fuliza cost me $since.",
                    ),
                    bars = emptyList(),
                    stats = listOf(
                        CardStat(Masked(Format.count(f.timesUsed)), plural(f.timesUsed, "time borrowed", "times borrowed")),
                        CardStat(Masked(Format.count(f.daysOwing)), plural(f.daysOwing, "day owing", "days owing")),
                    ),
                    sheetTitle = "Share your Fuliza cost",
                )
            }

            WrappedStory.TYPICAL_MONTH -> {
                val m = r.typicalMonth
                val high = m?.highest
                val low = m?.lowest
                card(
                    headline = Masked(m?.let { Format.ksh(it.average) } ?: "–", high?.let(::monthName) ?: "This month"),
                    sub = Masked(
                        "is my typical month of M-Pesa fees $since.",
                        "was my priciest month for M-Pesa fees $since.",
                    ),
                    stats = listOfNotNull(
                        high?.let { CardStat(Masked(Format.ksh(it.fees), monthName(it)), "in ${monthName(it)}", "priciest month") },
                        low?.let { CardStat(Masked(Format.ksh(it.fees), monthName(it)), "in ${monthName(it)}", "cheapest month") },
                    ),
                    bars = monthBars,
                )
            }

            WrappedStory.PEAKS -> {
                val peak = r.peaks.first()
                val day = r.peaks.firstOrNull { it.span == Peak.Span.DAY && it !== peak }
                val span = peak.span.name.lowercase()
                card(
                    headline = Masked(peakLabel(peak)),
                    sub = Masked(
                        "was my priciest $span for M-Pesa fees: ${Format.ksh(peak.fees)} on ${Format.kshCompact(peak.moneyOut)} sent.",
                        "was my priciest $span for M-Pesa fees.",
                    ),
                    stats = listOfNotNull(
                        CardStat(Masked(Format.ksh(peak.fees), Format.count(peak.transactions)), "in fees that $span", "transactions that $span"),
                        day?.let { CardStat(Masked(Format.ksh(it.fees), Format.date(it.start)), "on ${Format.date(it.start)}", "priciest day") },
                    ),
                )
            }
        }
    }

    fun forDashboard(d: Dashboard): ShareCard {
        val s = d.summary
        val (rangeEyebrow, rangeText) = when (d.range) {
            DashboardRange.DAYS_30 -> "Last 30 days" to "in the last 30 days"
            DashboardRange.MONTHS_6 -> "Last 6 months" to "in the last 6 months"
            DashboardRange.THIS_YEAR -> "${d.end.year} so far" to "so far in ${d.end.year}"
            DashboardRange.ALL -> yearSpan(d.trackingSince.year, d.end.year) to "since ${d.trackingSince.year}"
        }
        val top = d.categories.firstOrNull()
        return ShareCard(
            id = "insights-${d.range.name.lowercase()}",
            tone = CardTone.GREEN,
            eyebrow = "My M-Pesa fees · $rangeEyebrow",
            headline = Masked(Format.ksh(s.totalFees), ratioHeadline(s.feePer1000)),
            sub = Masked(
                "paid in M-Pesa fees $rangeText.",
                "of everything I sent $rangeText went to M-Pesa fees.",
            ),
            bars = heights(d.bars.map { it.fees }),
            stats = listOfNotNull(
                s.feePer1000?.let { CardStat(Masked(Format.per1000(it)), "fee per KSh 1,000 sent") },
                top?.let { CardStat(Masked(Format.percent(it.share)), "from ${habit(it.category)}") },
            ),
            sheetTitle = "Share your fees",
        )
    }

    fun periodLabel(r: WrappedReport): String = when (val p = r.period) {
        WrappedPeriod.AllTime -> yearSpan(r.range.start.year, r.range.endInclusive.year)
        is WrappedPeriod.OfYear -> if (r.inProgress) "${p.year} so far" else "${p.year}"
    }

    internal fun heights(values: List<Money>): List<Float> = normalise(values.map { it.cents.toFloat() })

    /** fee per 1,000 → the share of money sent, e.g. 14.2 → "1.4%". */
    private fun ratioHeadline(per1000: Double?): String = Format.per1000AsPercent(per1000)

    private fun yearSpan(from: Int, to: Int) = if (from == to) "$from" else "$from–$to"

    private fun habit(c: io.github.sajeyks.greencost.core.model.FeeCategory) = CategoryText.habit(c).lowercase()

    private fun plural(n: Int, one: String, many: String) = if (n == 1) one else many

    private fun peakLabel(p: Peak): String = when (p.span) {
        Peak.Span.YEAR -> "${p.start.year}"
        Peak.Span.MONTH -> Format.monthYear(p.start)
        Peak.Span.WEEK -> "Week of ${Format.date(p.start)}"
        Peak.Span.DAY -> Format.date(p.start)
    }

    private fun monthName(bar: MonthBar): String {
        val name = bar.month.getDisplayName(TextStyle.SHORT, Locale.US)
        return if (bar.year != null) "$name ${bar.year}" else bar.month.getDisplayName(TextStyle.FULL, Locale.US)
    }

    private fun normalise(values: List<Float>): List<Float> {
        val top = values.maxOrNull()?.takeIf { it > 0f } ?: return emptyList()
        return values.map { (it / top).coerceIn(0f, 1f) }
    }
}

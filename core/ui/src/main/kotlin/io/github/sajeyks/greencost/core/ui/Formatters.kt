package io.github.sajeyks.greencost.core.ui

import io.github.sajeyks.greencost.core.model.Money
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** The one place money and dates become text. Screens and share cards both use these. */
object Format {
    private val symbols = DecimalFormatSymbols(Locale.US)
    private val whole = DecimalFormat("#,##0", symbols).apply { roundingMode = RoundingMode.HALF_UP }
    private val cents = DecimalFormat("#,##0.00", symbols).apply { roundingMode = RoundingMode.HALF_UP }
    private val count = DecimalFormat("#,##0", symbols)
    private val oneDecimal = DecimalFormat("0.#", symbols)
    private val twoDecimals = DecimalFormat("0.0#", symbols).apply { roundingMode = RoundingMode.HALF_UP }
    private val percent = DecimalFormat("0", symbols).apply { roundingMode = RoundingMode.HALF_UP }
    private val weekdayDayMonthYear = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.US)
    private val weekdayDayMonth = DateTimeFormatter.ofPattern("EEE d MMM", Locale.US)
    private val dayMonth = DateTimeFormatter.ofPattern("d MMM", Locale.US)
    private val monthName = DateTimeFormatter.ofPattern("MMMM", Locale.US)
    private val monthYear = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)
    private val dayMonthYear = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)

    const val HIDDEN = "KSh ••••"

    /** "KSh 14,208" (whole shillings) or "KSh 33.50" with [showCents]. */
    fun ksh(money: Money, showCents: Boolean = false, hidden: Boolean = false): String {
        if (hidden) return HIDDEN
        val f = if (showCents) cents else whole
        val sign = if (money.cents < 0) "−" else ""
        return "${sign}KSh ${f.format(money.shillings.abs())}"
    }

    /** Short form for big amounts: "KSh 303K", "KSh 1.4M". */
    fun kshCompact(money: Money, hidden: Boolean = false): String {
        if (hidden) return HIDDEN
        val v = money.shillings.toDouble()
        return when {
            v >= 1_000_000 -> "KSh ${oneDecimal.format(v / 1_000_000)}M"
            v >= 100_000 -> "KSh ${whole.format(v / 1_000)}K"
            else -> ksh(money)
        }
    }

    /** Fee per KSh 1,000, e.g. "KSh 12.60". */
    fun per1000(value: Double?): String = value?.let { "KSh ${cents.format(it)}" } ?: "–"

    /**
     * Fee per KSh 1,000 as a share of the money sent: 3.26 -> "0.33%", 17.19 -> "1.7%".
     * A second reading beside the shillings, never instead of them: small percentages
     * make fees look like nothing.
     */
    fun per1000AsPercent(value: Double?): String = value?.let {
        val pct = it / 10
        "${(if (pct < 1) twoDecimals else oneDecimal).format(pct)}%"
    } ?: "–"

    fun count(n: Int): String = count.format(n)

    /** 0.46 -> "46%". */
    fun percent(share: Double): String = "${percent.format(share * 100)}%"

    /** "Wed 24 Dec 2025", or "Wed 24 Dec" when the year is already clear. */
    fun weekdayDate(date: LocalDate, withYear: Boolean = true): String =
        date.format(if (withYear) weekdayDayMonthYear else weekdayDayMonth)

    /** "24 Dec 2025", or "24 Dec". */
    fun date(date: LocalDate, withYear: Boolean): String = if (withYear) date(date) else date.format(dayMonth)

    /** "Dec 2025", or "December". */
    fun month(date: LocalDate, withYear: Boolean): String = if (withYear) monthYear(date) else date.format(monthName)

    fun monthYear(date: LocalDate): String = date.format(monthYear)

    fun date(date: LocalDate): String = date.format(dayMonthYear)

    /**
     * "almost 6 years", "2 years", "8 months", "12 days" between two dates. Rounds down, except
     * that 9+ months past a whole year reads as "almost" the next one.
     */
    fun span(from: LocalDate, to: LocalDate): String {
        val totalMonths = ChronoUnit.MONTHS.between(from, to)
        val years = totalMonths / 12
        if (totalMonths % 12 >= 9) return "almost ${plural(years + 1, "year")}"
        if (years >= 1) return plural(years, "year")
        val months = ChronoUnit.MONTHS.between(from, to)
        if (months >= 1) return plural(months, "month")
        return plural(maxOf(1, ChronoUnit.DAYS.between(from, to)), "day")
    }

    private fun plural(n: Long, unit: String) = if (n == 1L) "1 $unit" else "$n ${unit}s"
}

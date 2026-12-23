package io.github.sajeyks.greencost.core.parser

import io.github.sajeyks.greencost.core.model.Money
import java.time.LocalDate
import java.time.LocalDateTime

/** Building blocks shared by every message matcher. Tolerant of spacing and "Ksh" spellings. */
internal object Patterns {
    const val AMT = """Ksh\.?\s?([\d,]+(?:\.\d{1,2})?)"""
    private const val DATE = """(\d{1,2})/(\d{1,2})/(\d{2,4})"""
    const val ON_DATE = """on $DATE at (\d{1,2}):(\d{2})\s?([AP]M)"""

    private val opts = setOf(RegexOption.IGNORE_CASE)

    val receipt = Regex("""^([A-Z0-9]{10})\s+confirmed""", opts)
    val dateTime = Regex(ON_DATE, opts)
    val fee = Regex("""Transaction cost,?\s*$AMT""", opts)
    val balance = Regex("""M-PESA balance (?:is|was)\s*$AMT""", opts)
    private val namePhone = Regex("""^(.*?)\s*((?:\+?254|0)\d[\d*]{6,10})$""")

    fun regex(pattern: String) = Regex(pattern, opts)

    fun money(text: String?): Money? = text?.let(Money::parse)

    fun dateTimeIn(body: String): LocalDateTime? {
        val m = dateTime.find(body) ?: return null
        val (d, mo, y, h, mi, ap) = m.destructured
        return toDateTime(d, mo, y, h, mi, ap)
    }

    fun toDateTime(d: String, mo: String, y: String, h: String, mi: String, ap: String): LocalDateTime? {
        val date = toDate(d, mo, y) ?: return null
        var hour = h.toInt() % 12
        if (ap.equals("PM", ignoreCase = true)) hour += 12
        val minute = mi.toInt()
        if (minute > 59) return null
        return date.atTime(hour, minute)
    }

    fun toDate(d: String, mo: String, y: String): LocalDate? {
        val year = y.toInt().let { if (it < 100) 2000 + it else it }
        return runCatching { LocalDate.of(year, mo.toInt(), d.toInt()) }.getOrNull()
    }

    /** "JOHN DOE 0712345678" -> ("JOHN DOE", "0712345678"); "JANE SHOP" -> ("JANE SHOP", null). */
    fun splitNamePhone(text: String): Pair<String?, String?> {
        val t = text.trim().trimEnd('.')
        val m = namePhone.find(t) ?: return t.ifBlank { null } to null
        return m.groupValues[1].trim().ifBlank { null } to m.groupValues[2]
    }

    fun normalize(body: String): String = body.replace(Regex("""\s+"""), " ").trim()
}

package io.github.sajeyks.greencost.core.model

import java.math.BigDecimal
import java.math.RoundingMode

/** Kenyan shillings held as whole cents, so sums never drift. */
@JvmInline
value class Money(val cents: Long) : Comparable<Money> {
    operator fun plus(other: Money) = Money(cents + other.cents)
    operator fun minus(other: Money) = Money(cents - other.cents)
    operator fun unaryMinus() = Money(-cents)
    operator fun times(factor: Int) = Money(cents * factor)

    /** Splits evenly, rounding half up to the cent. */
    fun dividedBy(parts: Long): Money {
        require(parts > 0) { "parts must be positive" }
        return Money(Math.floorDiv(cents * 2 + parts, parts * 2))
    }

    /** This amount as a share of [whole], 0..1. */
    fun fractionOf(whole: Money): Double = if (whole.cents == 0L) 0.0 else cents.toDouble() / whole.cents
    override fun compareTo(other: Money) = cents.compareTo(other.cents)

    val isZero: Boolean get() = cents == 0L
    val isPositive: Boolean get() = cents > 0L
    val shillings: BigDecimal get() = BigDecimal.valueOf(cents, 2)

    /** How many of this per 1,000 of [base]: fee per KSh 1,000 moved. Null when base is zero. */
    fun per1000Of(base: Money): Double? =
        if (base.cents == 0L) null else cents.toDouble() * 1000.0 / base.cents.toDouble()

    override fun toString() = "KSh ${shillings.setScale(2, RoundingMode.UNNECESSARY).toPlainString()}"

    companion object {
        val ZERO = Money(0)

        /** Parses "1,500.00", "150", "0.5". Returns null if it is not a number. */
        fun parse(text: String): Money? {
            val clean = text.replace(",", "").trim()
            if (clean.isEmpty()) return null
            return clean.toBigDecimalOrNull()
                ?.setScale(2, RoundingMode.HALF_UP)
                ?.movePointRight(2)
                ?.longValueExact()
                ?.let(::Money)
        }

        fun ofShillings(whole: Long) = Money(whole * 100)
    }
}

fun Iterable<Money>.sum(): Money = fold(Money.ZERO) { acc, m -> acc + m }

inline fun <T> Iterable<T>.sumOfMoney(selector: (T) -> Money): Money =
    fold(Money.ZERO) { acc, item -> acc + selector(item) }

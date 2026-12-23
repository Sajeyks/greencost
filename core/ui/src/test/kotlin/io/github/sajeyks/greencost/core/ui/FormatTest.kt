package io.github.sajeyks.greencost.core.ui

import io.github.sajeyks.greencost.core.model.Money
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class FormatTest {
    @Test fun wholeShillingsWithSeparators() = assertEquals("KSh 14,208", Format.ksh(Money(1_420_750)))
    @Test fun cents() = assertEquals("KSh 33.50", Format.ksh(Money(3_350), showCents = true))
    @Test fun hidden() = assertEquals(Format.HIDDEN, Format.ksh(Money(100), hidden = true))
    @Test fun spanAlmost() = assertEquals("almost 6 years", Format.span(LocalDate.of(2021, 1, 5), LocalDate.of(2026, 12, 1)))
    @Test fun spanYears() = assertEquals("2 years", Format.span(LocalDate.of(2024, 1, 5), LocalDate.of(2026, 6, 1)))
    @Test fun spanMonths() = assertEquals("1 month", Format.span(LocalDate.of(2026, 1, 5), LocalDate.of(2026, 2, 20)))
    @Test fun compact() {
        assertEquals("KSh 303K", Format.kshCompact(Money.ofShillings(302_600)))
        assertEquals("KSh 1.4M", Format.kshCompact(Money.ofShillings(1_412_600)))
        assertEquals("KSh 31,200", Format.kshCompact(Money.ofShillings(31_200)))
    }
    @Test fun percent() = assertEquals("46%", Format.percent(0.458))
    @Test fun per1000AsPercent() {
        assertEquals("0.33%", Format.per1000AsPercent(3.26))
        assertEquals("0.5%", Format.per1000AsPercent(5.0))
        assertEquals("1.7%", Format.per1000AsPercent(17.19))
        assertEquals("–", Format.per1000AsPercent(null))
    }
    @Test fun weekday() = assertEquals("Wed 24 Dec 2025", Format.weekdayDate(LocalDate.of(2025, 12, 24)))
}

package io.github.sajeyks.greencost.core.insights

import io.github.sajeyks.greencost.core.model.DataSource
import io.github.sajeyks.greencost.core.model.FeeCategory
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month

class WrappedTest {
    private var n = 0
    private fun ksh(v: Long) = Money.ofShillings(v)
    private val today = LocalDate.of(2026, 12, 23)

    private fun tx(kind: TransactionKind, amount: Long, fee: Long?, at: String, related: String? = null): Transaction {
        val code = "C" + (n++).toString().padStart(9, '0')
        return Transaction(
            key = Transaction.keyFor(code, kind, n.toLong()), receiptCode = code, kind = kind,
            amount = ksh(amount), fee = fee?.let(::ksh), occurredAt = LocalDateTime.parse(at),
            sources = setOf(DataSource.SMS), relatedReceipt = related, smsId = n.toLong(), parserVersion = 1,
        )
    }

    private val history = listOf(
        tx(TransactionKind.SEND_MONEY, 1000, 13, "2025-01-05T10:00"),
        tx(TransactionKind.WITHDRAW, 2000, 29, "2025-01-20T10:00"),
        tx(TransactionKind.SEND_MONEY, 500, 7, "2025-03-02T10:00"),
        tx(TransactionKind.SEND_MONEY, 1000, 13, "2026-12-01T09:00"),
        tx(TransactionKind.WITHDRAW, 5000, 67, "2026-12-01T18:00"),
        tx(TransactionKind.PAYBILL, 1000, 0, "2026-12-03T18:00"),
        tx(TransactionKind.RECEIVED, 9000, null, "2026-12-04T18:00"),
    )

    @Test fun `all time covers first message to today`() {
        val r = WrappedReport.build(history, WrappedPeriod.AllTime, today)!!
        assertEquals(LocalDate.of(2025, 1, 5)..today, r.range)
        assertEquals(ksh(129), r.summary.totalFees)
        assertFalse(r.inProgress)
        assertEquals(718L, r.daysCovered)
    }

    @Test fun `categories are ranked with shares and per 1,000`() {
        val r = WrappedReport.build(history, WrappedPeriod.AllTime, today)!!
        assertEquals(listOf(FeeCategory.WITHDRAW, FeeCategory.SEND_MONEY), r.categories.map { it.category })
        val withdraw = r.categories.first()
        assertEquals(ksh(96), withdraw.fees)
        assertEquals(96.0 / 129, withdraw.share, 1e-9)
        assertEquals(2, withdraw.count)
        assertEquals(FeeCategory.WITHDRAW, r.priciestPer1000!!.category)
        assertEquals(ksh(67), r.priciestFee!!.fee)
    }

    @Test fun `typical month averages every month in the span, empty ones included`() {
        val t = WrappedReport.build(history, WrappedPeriod.AllTime, today)!!.typicalMonth!!
        // Jan 2025 .. Dec 2026 = 24 months, KSh 129 in fees.
        assertEquals(24, t.monthsCounted)
        assertEquals(Money(538), t.average)
        assertEquals(Month.DECEMBER, t.highest!!.month)
        assertEquals(12, t.bars.size)
        val g = t.growth!!
        assertEquals(2025, g.fromYear)
        assertEquals(2026, g.toYear)
        assertTrue(g.isUp)
    }

    @Test fun `year wrapped is in progress during that year and compares with last year`() {
        val r = WrappedReport.build(history, WrappedPeriod.OfYear(2026), today)!!
        assertTrue(r.inProgress)
        assertEquals(ksh(80), r.summary.totalFees)
        assertEquals(2025, r.typicalMonth!!.growth!!.fromYear)
        assertEquals(listOf(Peak.Span.MONTH, Peak.Span.WEEK, Peak.Span.DAY), r.peaks.map { it.span })
        val day = r.peaks.last()
        assertEquals(LocalDate.of(2026, 12, 1), day.start)
        assertEquals(ksh(80), day.fees)
        assertEquals(2, day.transactions)
    }

    @Test fun `all time peaks include the year when there is more than one`() {
        val r = WrappedReport.build(history, WrappedPeriod.AllTime, today)!!
        assertEquals(listOf(Peak.Span.YEAR, Peak.Span.MONTH, Peak.Span.DAY), r.peaks.map { it.span })
        assertEquals(LocalDate.of(2026, 1, 1), r.peaks.first().start)
        assertEquals(FeeCategory.WITHDRAW, r.peaks.first().mix.first().first)
    }

    @Test fun `reversed transfers do not count`() {
        val sent = tx(TransactionKind.SEND_MONEY, 1000, 13, "2026-06-01T10:00")
        val back = tx(TransactionKind.REVERSAL, 1000, null, "2026-06-01T11:00", related = sent.receiptCode)
        assertNull(WrappedReport.build(listOf(sent, back), WrappedPeriod.AllTime, today))
    }

    @Test fun `year unlocks on 1 December`() {
        assertFalse(WrappedPeriod.isYearUnlocked(2026, LocalDate.of(2026, 11, 30)))
        assertTrue(WrappedPeriod.isYearUnlocked(2026, LocalDate.of(2026, 12, 1)))
        assertEquals(listOf(2026, 2025), WrappedReport.yearsWithData(history))
    }

    @Test fun `money splits round half up`() {
        assertEquals(Money(538), ksh(129).dividedBy(24)) // 537.5 cents
        assertEquals(Money(3), Money(10).dividedBy(3))
    }
}

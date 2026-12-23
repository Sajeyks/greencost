package io.github.sajeyks.greencost.core.insights

import io.github.sajeyks.greencost.core.model.DataSource
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

class DashboardTimelineTest {
    private var n = 0
    private fun ksh(v: Long) = Money.ofShillings(v)
    private val today = LocalDate.of(2026, 12, 23)

    private fun tx(kind: TransactionKind, amount: Long, fee: Long?, at: String): Transaction {
        val code = "D" + (n++).toString().padStart(9, '0')
        return Transaction(
            key = Transaction.keyFor(code, kind, n.toLong()), receiptCode = code, kind = kind, amount = ksh(amount),
            fee = fee?.let(::ksh), occurredAt = LocalDateTime.parse(at), sources = setOf(DataSource.SMS),
            smsId = n.toLong(), parserVersion = 1,
        )
    }

    private val data = listOf(
        tx(TransactionKind.SEND_MONEY, 1000, 13, "2025-12-10T10:00"),
        tx(TransactionKind.SEND_MONEY, 1000, 13, "2026-11-20T10:00"),
        tx(TransactionKind.SEND_MONEY, 1010, 23, "2026-12-01T10:00"), // just over the 1,000 band
        tx(TransactionKind.WITHDRAW, 500, 29, "2026-12-05T10:00"),
        tx(TransactionKind.WITHDRAW, 800, 29, "2026-12-20T10:00"),
    )

    @Test fun `30 days compares with the 30 before`() {
        val d = Dashboard.build(data, DashboardRange.DAYS_30, today)!!
        assertEquals(LocalDate.of(2026, 11, 24), d.start)
        assertEquals(ksh(81), d.summary.totalFees)
        assertEquals(ksh(13), d.previous!!.totalFees)
        assertEquals((81.0 - 13) / 13, d.change!!, 1e-9)
        assertEquals(Bucket.WEEK, d.bucket)
        assertEquals(LocalDate.of(2026, 11, 23), d.bars.first().start)
        assertEquals(3, d.latestFees.size)
    }

    @Test fun `this year skips the comparison when last year is mostly before the data`() {
        val d = Dashboard.build(data, DashboardRange.THIS_YEAR, today)!!
        assertEquals(12, d.bars.size)
        assertNull(d.previous)
    }

    @Test fun `all time has yearly bars and no comparison`() {
        val d = Dashboard.build(data, DashboardRange.ALL, today)!!
        assertEquals(listOf(2025, 2026), d.bars.map { it.start.year })
        assertNull(d.previous)
    }

    @Test fun `savings tips use the user's own fees`() {
        val s = Savings.of(data)
        assertEquals(2, s.smallWithdrawals!!.count)
        assertEquals(ksh(58), s.smallWithdrawals!!.fees)
        assertEquals(1, s.overBand!!.count)
        assertEquals(ksh(10), s.overBand!!.extra)
    }

    @Test fun `timeline lists every month and heat levels`() {
        val t = Timeline.build(data, today)!!
        assertEquals(listOf(2026, 2025), t.years.map { it.year })
        val dec26 = t.years.first().months.last()
        assertEquals(YearMonth.of(2026, 12), dec26.month)
        assertEquals(ksh(81), dec26.fees)
        assertEquals(0, t.heatLevel(t.years.first().months.first()))
        assertEquals(5, t.heatLevel(dec26))
        assertEquals(3, t.monthsWithData)
    }
}

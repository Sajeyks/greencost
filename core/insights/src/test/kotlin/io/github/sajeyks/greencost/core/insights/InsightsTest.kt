package io.github.sajeyks.greencost.core.insights

import io.github.sajeyks.greencost.core.model.DataSource
import io.github.sajeyks.greencost.core.model.FeeCategory
import io.github.sajeyks.greencost.core.model.FulizaDetails
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.YearMonth

class InsightsTest {
    private var n = 0
    private fun ksh(v: Long) = Money.ofShillings(v)

    private fun tx(
        kind: TransactionKind,
        amount: Long,
        fee: Long? = null,
        at: String = "2026-01-10T10:00",
        code: String? = "C" + (n++).toString().padStart(9, '0'),
        fuliza: FulizaDetails? = null,
        related: String? = null,
    ) = Transaction(
        key = Transaction.keyFor(code, kind, n.toLong()),
        receiptCode = code,
        kind = kind,
        amount = ksh(amount),
        fee = fee?.let(::ksh),
        occurredAt = LocalDateTime.parse(at),
        sources = setOf(DataSource.SMS),
        fuliza = fuliza,
        relatedReceipt = related,
        smsId = n.toLong(),
        parserVersion = 1,
    )

    @Test fun `fee per 1,000 uses money moved out only`() {
        val s = FeeSummary.of(
            listOf(
                tx(TransactionKind.SEND_MONEY, 1000, 13),
                tx(TransactionKind.WITHDRAW, 1000, 29),
                tx(TransactionKind.PAYBILL, 2000, 0),
                tx(TransactionKind.RECEIVED, 5000),
                tx(TransactionKind.SAVINGS_IN, 3000, 0),
            ),
        )
        assertEquals(ksh(42), s.totalFees)
        assertEquals(ksh(4000), s.moneyOut)
        assertEquals(10.5, s.feePer1000!!, 0.0001)
        assertEquals(2, s.feeBearingCount)
        assertEquals(ksh(21), s.averageFee)
        assertEquals(mapOf(FeeCategory.SEND_MONEY to ksh(13), FeeCategory.WITHDRAW to ksh(29)), s.byCategory)
    }

    @Test fun `till and Pochi fees are counted when stated`() {
        val s = FeeSummary.of(listOf(tx(TransactionKind.BUY_GOODS, 500, 2), tx(TransactionKind.POCHI, 200, 7)))
        assertEquals(ksh(9), s.byCategory[FeeCategory.TILL_AND_POCHI])
    }

    @Test fun `a reversed transfer and its fee drop out`() {
        val sent = tx(TransactionKind.SEND_MONEY, 1000, 13, code = "AAAAAAAAA1")
        val rev = tx(TransactionKind.REVERSAL, 1000, related = "AAAAAAAAA1")
        val s = FeeSummary.of(listOf(sent, rev, tx(TransactionKind.SEND_MONEY, 500, 7)))
        assertEquals(ksh(7), s.totalFees)
        assertEquals(1, s.transactionCount)
    }

    @Test fun `Fuliza daily charges come from repaid minus borrowed`() {
        val draw = tx(TransactionKind.FULIZA_DRAW, 500, 5, at = "2026-01-01T10:00", fuliza = FulizaDetails(accessFee = ksh(5), outstandingAfter = ksh(505)))
        val repay = tx(TransactionKind.FULIZA_REPAY, 520, code = null, at = "2026-01-08T09:00", fuliza = FulizaDetails(fullyRepaid = true))
        val f = FeeSummary.of(listOf(draw, repay)).fuliza
        assertEquals(1, f.timesUsed)
        assertEquals(ksh(5), f.accessFees)
        assertEquals(ksh(15), f.dailyCharges)
        assertEquals(ksh(20), f.totalCost)
        assertEquals(7, f.daysOwing)
        assertEquals(40.0, f.costPer1000Borrowed!!, 0.0001)
    }

    @Test fun `open Fuliza cycle estimates from the last outstanding balance`() {
        val d1 = tx(TransactionKind.FULIZA_DRAW, 300, 3, at = "2026-02-01T10:00", fuliza = FulizaDetails(accessFee = ksh(3), outstandingAfter = ksh(303)))
        val d2 = tx(TransactionKind.FULIZA_DRAW, 200, 2, at = "2026-02-04T10:00", fuliza = FulizaDetails(accessFee = ksh(2), outstandingAfter = ksh(512)))
        val f = FulizaSummary.of(listOf(d1, d2))
        assertTrue(f.hasEstimate)
        assertEquals(2, f.timesUsed)
        assertEquals(ksh(12), f.totalCost)
        assertEquals(ksh(7), f.dailyCharges)
    }

    @Test fun `all-in cost adds Fuliza to fees`() {
        val s = FeeSummary.of(
            listOf(
                tx(TransactionKind.SEND_MONEY, 1000, 13),
                tx(TransactionKind.FULIZA_DRAW, 500, 5, fuliza = FulizaDetails(accessFee = ksh(5), outstandingAfter = ksh(505))),
                tx(TransactionKind.FULIZA_REPAY, 520, code = null, at = "2026-01-12T10:00", fuliza = FulizaDetails(fullyRepaid = true)),
            ),
        )
        assertEquals(ksh(13), s.totalFees)
        assertEquals(ksh(33), s.allInCost)
    }

    @Test fun `monthly fees fill empty months`() {
        val months = listOf(
            tx(TransactionKind.SEND_MONEY, 1000, 13, at = "2026-01-05T10:00"),
            tx(TransactionKind.SEND_MONEY, 1000, 13, at = "2026-03-05T10:00"),
        ).monthlyFees()
        assertEquals(listOf(YearMonth.of(2026, 1), YearMonth.of(2026, 2), YearMonth.of(2026, 3)), months.map { it.month })
        assertEquals(Money.ZERO, months[1].fees)
    }
}

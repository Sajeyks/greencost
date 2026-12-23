package io.github.sajeyks.greencost.core.insights

import io.github.sajeyks.greencost.core.model.DataSource
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class GapsAndEstimatesTest {
    private var n = 0
    private fun ksh(v: Long) = Money.ofShillings(v)

    private fun tx(kind: TransactionKind, amount: Long, fee: Long?, at: String, balance: Long? = null) = Transaction(
        key = "C${n++}/TX",
        receiptCode = "C$n",
        kind = kind,
        amount = ksh(amount),
        fee = fee?.let(::ksh),
        occurredAt = LocalDateTime.parse(at),
        balanceAfter = balance?.let(::ksh),
        sources = setOf(DataSource.SMS),
        parserVersion = 1,
    )

    @Test fun `a balance that adds up has no gaps`() {
        val all = listOf(
            tx(TransactionKind.RECEIVED, 1000, null, "2025-03-01T09:00", balance = 1000),
            tx(TransactionKind.SEND_MONEY, 500, 7, "2025-03-02T09:00", balance = 493),
            tx(TransactionKind.BUY_GOODS, 93, 0, "2025-03-03T09:00", balance = 400),
        )
        assertTrue(BalanceGaps.find(all).isEmpty())
    }

    @Test fun `a missing withdrawal shows up as money gone unrecorded`() {
        val all = listOf(
            tx(TransactionKind.RECEIVED, 5000, null, "2025-03-01T09:00", balance = 5000),
            // A 2,000 withdrawal (fee 29) happened here, but its SMS is gone.
            tx(TransactionKind.SEND_MONEY, 500, 7, "2025-03-05T09:00", balance = 2464),
        )
        val gap = BalanceGaps.find(all).single()
        assertTrue(gap.missingOut)
        assertEquals(ksh(-2029), gap.unexplained)
        assertEquals(LocalDateTime.parse("2025-03-05T09:00"), gap.before)
    }

    @Test fun `same-minute messages in either order are not a gap`() {
        val all = listOf(
            tx(TransactionKind.RECEIVED, 1000, null, "2025-03-01T09:00", balance = 1000),
            tx(TransactionKind.SEND_MONEY, 100, 0, "2025-03-01T10:00", balance = 1200),
            tx(TransactionKind.RECEIVED, 300, null, "2025-03-01T10:00", balance = 1300),
        )
        assertTrue(BalanceGaps.find(all).isEmpty())
    }

    @Test fun `fees are estimated from the nearest similar transaction only`() {
        val all = listOf(
            tx(TransactionKind.SEND_MONEY, 800, 13, "2023-05-01T09:00"),
            tx(TransactionKind.SEND_MONEY, 900, 15, "2024-05-01T09:00"),
            tx(TransactionKind.SEND_MONEY, 700, null, "2024-04-01T09:00"),
            tx(TransactionKind.SEND_MONEY, 9000, null, "2024-04-01T10:00"),
            tx(TransactionKind.AIRTIME, 50, null, "2024-04-01T11:00"),
        )
        val out = FeeEstimator.fill(all)
        assertEquals(ksh(15), out[2].fee)
        assertTrue(out[2].feeEstimated)
        assertNull("no example in that band", out[3].fee)
        assertNull("airtime is never charged", out[4].fee)
        assertFalse(out[0].feeEstimated)
    }
}

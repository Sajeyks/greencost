package io.github.sajeyks.greencost.core.data

import io.github.sajeyks.greencost.core.model.DataSource
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class TransactionMergerTest {
    private fun tx(
        fee: Long? = 13,
        amount: Long = 1000,
        sources: Set<DataSource> = setOf(DataSource.SMS),
        smsId: Long? = 1,
        version: Int = 1,
        estimated: Boolean = false,
        balance: Long? = 500,
        kind: TransactionKind = TransactionKind.SEND_MONEY,
    ) = Transaction(
        key = "QAB1CD2EF3/TX",
        receiptCode = "QAB1CD2EF3",
        kind = kind,
        amount = Money.ofShillings(amount),
        fee = fee?.let(Money::ofShillings),
        feeEstimated = estimated,
        occurredAt = LocalDateTime.of(2026, 1, 1, 10, 0),
        balanceAfter = balance?.let(Money::ofShillings),
        sources = sources,
        smsId = smsId,
        parserVersion = version,
    )

    @Test fun `new key is added`() {
        assertTrue(TransactionMerger.merge(null, tx()) is TransactionMerger.Outcome.Added)
    }

    @Test fun `reading the same SMS twice changes nothing`() {
        assertTrue(TransactionMerger.merge(tx(), tx()) is TransactionMerger.Outcome.Unchanged)
    }

    @Test fun `statement confirms an SMS transaction without doubling it`() {
        val o = TransactionMerger.merge(tx(), tx(sources = setOf(DataSource.PDF), smsId = null, balance = null))
        assertTrue(o is TransactionMerger.Outcome.Merged)
        assertEquals(setOf(DataSource.SMS, DataSource.PDF), o.result.sources)
        assertEquals(Money.ofShillings(13), o.result.fee)
    }

    @Test fun `stated fee replaces an estimated one`() {
        val o = TransactionMerger.merge(tx(fee = 15, estimated = true), tx(fee = 13, sources = setOf(DataSource.PDF), smsId = null))
        assertEquals(Money.ofShillings(13), o.result.fee)
        assertEquals(false, o.result.feeEstimated)
    }

    @Test fun `disagreement keeps the statement figure and reports a conflict`() {
        val o = TransactionMerger.merge(tx(fee = 13), tx(fee = 15, sources = setOf(DataSource.PDF), smsId = null))
        assertTrue(o is TransactionMerger.Outcome.Conflict)
        assertEquals(Money.ofShillings(15), o.result.fee)
    }

    @Test fun `newer parser re-reads the same SMS`() {
        val o = TransactionMerger.merge(tx(fee = null, version = 1), tx(fee = 13, version = 2))
        assertTrue(o is TransactionMerger.Outcome.Merged)
        assertEquals(2, o.result.parserVersion)
    }

    @Test fun `a statement's type wins over the SMS guess`() {
        val pdf = tx(sources = setOf(DataSource.PDF), smsId = null, kind = TransactionKind.POCHI)
        val merged = TransactionMerger.merge(tx(), pdf).result
        assertEquals(TransactionKind.POCHI, merged.kind)
        assertEquals(setOf(DataSource.SMS, DataSource.PDF), merged.sources)
        // A later rescan of the SMS keeps it.
        val rescanned = TransactionMerger.merge(merged, tx(version = 9)).result
        assertEquals(TransactionKind.POCHI, rescanned.kind)
    }
}

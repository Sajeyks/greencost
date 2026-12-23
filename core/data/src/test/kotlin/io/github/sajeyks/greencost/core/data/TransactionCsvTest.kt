package io.github.sajeyks.greencost.core.data

import io.github.sajeyks.greencost.core.model.Counterparty
import io.github.sajeyks.greencost.core.model.DataSource
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class TransactionCsvTest {
    @Test
    fun writesOneRowPerTransactionWithQuoting() {
        val t = Transaction(
            key = "QK1/TX", receiptCode = "QK1", kind = TransactionKind.PAYBILL,
            amount = Money.parse("1,250.50")!!, fee = Money.ofShillings(23),
            counterparty = Counterparty(name = "KPLC, PREPAID"),
            occurredAt = LocalDateTime.of(2026, 3, 4, 9, 5), sources = setOf(DataSource.SMS, DataSource.PDF), parserVersion = 1,
        )
        val out = StringBuilder().also { TransactionCsv.write(listOf(t), it) }.toString().split("\r\n")
        assertEquals(TransactionCsv.HEADER.joinToString(","), out[0])
        assertEquals("2026-03-04,09:05,QK1,paybill,paybill,\"KPLC, PREPAID\",1250.50,23.00,no,,,sms+pdf", out[1])
    }

    @Test
    fun neutralisesFormulas() {
        assertEquals("'=HYPERLINK(1)", TransactionCsv.escape("=HYPERLINK(1)"))
        assertEquals("-12.50", TransactionCsv.escape("-12.50"))
    }
}

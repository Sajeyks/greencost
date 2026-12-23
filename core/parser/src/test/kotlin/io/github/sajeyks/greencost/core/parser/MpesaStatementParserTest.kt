package io.github.sajeyks.greencost.core.parser

import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.TransactionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class MpesaStatementParserTest {
    private val parser = MpesaStatementParser()
    private fun ksh(s: String) = Money.parse(s)!!

    // Text as PdfBox extracts it: header noise, wrapped details, charges as separate rows.
    private val statement = """
        M-PESA STATEMENT
        Customer Name: JANE DOE
        Page 1 of 3
        Receipt No. Completion Time Details Transaction Status Paid In Withdrawn Balance
        QAB1CD2EF3 2023-01-05 19:45:12 Customer Transfer to 2547******678 - JOHN DOE Completed -1,500.00 3,210.50
        QAB1CD2EF3 2023-01-05 19:45:12 Customer Transfer of Funds Charge Completed -23.00 3,187.50
        SBF5GH6IJ7 2023-01-09 10:01:33 Customer Withdrawal At Agent Till 123456 - JANE
        AGENCIES Kasarani Completed -5,000.00 660.50
        SBF5GH6IJ7 2023-01-09 10:01:33 Withdrawal Charge Completed -67.00 593.50
        SBD3EF4GH5 2023-01-07 13:10:00 Pay Bill Online to 888880 - KPLC PREPAID Acc. 12345678901 Completed -1,000.00 2,010.50
        SBG6HI7JK8 2023-01-10 15:15:20 Funds received from - 2547******000 MARY WANJIKU Completed 2,500.00 3,160.50
        SBX1XX1XX1 2023-01-11 08:00:00 Customer Transfer to 2547******111 - FAILED GUY Failed -100.00 3,160.50
        SBZ9ZZ9ZZ9 2023-01-12 09:00:00 Something brand new Completed -10.00 3,150.50
        SBQ1QQ1QQ1 2023-01-13 09:30:00 OverDraft of Credit Party Completed 150.00 150.00
        SBQ1QQ1QQ1 2023-01-13 09:30:00 Customer Transfer to 2547******222 - BOB Completed -150.00 0.00
        Disclaimer: This record is produced for your information only.
    """.trimIndent()

    @Test fun `rows become transactions with charges as their fee`() {
        val r = parser.parse(statement)
        val send = r.transactions.first { it.receiptCode == "QAB1CD2EF3" }
        assertEquals(TransactionKind.SEND_MONEY, send.kind)
        assertEquals("QAB1CD2EF3/TX", send.key) // same key the SMS parser makes
        assertEquals(ksh("1500"), send.amount)
        assertEquals(ksh("23"), send.fee)
        assertEquals(LocalDateTime.of(2023, 1, 5, 19, 45, 12), send.occurredAt)
        assertEquals("JOHN DOE", send.counterparty?.name)
    }

    @Test fun `wrapped details are joined`() {
        val wd = parser.parse(statement).transactions.first { it.kind == TransactionKind.WITHDRAW }
        assertEquals(ksh("5000"), wd.amount)
        assertEquals(ksh("67"), wd.fee)
        assertTrue(wd.rawText!!.contains("Kasarani"))
    }

    @Test fun `paybill account and incoming money`() {
        val r = parser.parse(statement).transactions
        val bill = r.first { it.kind == TransactionKind.PAYBILL }
        assertEquals("12345678901", bill.counterparty?.account)
        assertEquals("888880", bill.counterparty?.number)
        assertEquals(ksh("0"), bill.fee) // no charge row = free
        val got = r.first { it.kind == TransactionKind.RECEIVED }
        assertNull(got.fee)
        assertEquals(ksh("2500"), got.amount)
    }

    @Test fun `failed rows are skipped and unknown ones counted`() {
        val r = parser.parse(statement)
        assertTrue(r.transactions.none { it.receiptCode == "SBX1XX1XX1" })
        assertEquals(1, r.notUnderstood)
    }

    @Test fun `Fuliza draw gets the same key as its SMS`() {
        val r = parser.parse(statement).transactions.filter { it.receiptCode == "SBQ1QQ1QQ1" }
        assertEquals(setOf("SBQ1QQ1QQ1/FZ", "SBQ1QQ1QQ1/TX"), r.map { it.key }.toSet())
    }

    @Test fun `other networks, banks, salaries and transfers from abroad are read`() {
        val text = """
            QAC1AA1AA1 2026-03-01 10:00:00 Offnet C2B Transfer to 2547******333 - PETER OTIENO Completed -2,000.00 8,000.00
            QAC1AA1AA1 2026-03-01 10:00:00 Offnet C2B Transfer Charge Completed -9.00 7,991.00
            QAC2BB2BB2 2026-03-02 11:00:00 Offnet B2C Transfer by 123456AIRTEL MONEY via API to - JANE DOE Completed 500.00 8,491.00
            QAC3CC3CC3 2026-03-03 12:00:00 Transfer from Bank 247247 - SOME BANK Completed 10,000.00 18,491.00
            QAC4DD4DD4 2026-03-04 13:00:00 Receive International Transfer From 999999 - REMIT CO Completed 3,000.00 21,491.00
            QAC5EE5EE5 2026-03-05 14:00:00 Salary Payment from 111111 - EMPLOYER LTD Completed 40,000.00 61,491.00
        """.trimIndent()
        val r = parser.parse(text)
        assertEquals(0, r.notUnderstood)
        val offnet = r.transactions.first { it.receiptCode == "QAC1AA1AA1" }
        assertEquals(TransactionKind.SEND_MONEY, offnet.kind)
        assertEquals(ksh("9"), offnet.fee)
        assertEquals(4, r.transactions.count { it.kind == TransactionKind.RECEIVED })
    }

    @Test fun `non-statement text says so`() {
        assertTrue(parser.parse("Hello, this is a letter.").looksEmpty)
    }
}

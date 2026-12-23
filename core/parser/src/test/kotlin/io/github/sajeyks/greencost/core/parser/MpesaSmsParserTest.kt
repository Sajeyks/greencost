package io.github.sajeyks.greencost.core.parser

import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.RawMessage
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Fixtures follow the public M-Pesa message formats with made-up names, numbers and codes.
 * Real redacted samples go in alongside these as we collect them (see plan.md §4.6).
 */
class MpesaSmsParserTest {
    private val parser = MpesaSmsParser()
    private var nextId = 1L

    private fun parse(body: String): ParseResult =
        parser.parse(RawMessage(nextId++, "MPESA", body, Instant.parse("2023-01-05T12:00:00Z")))

    private fun parsed(body: String): Transaction {
        val r = parse(body)
        assertTrue("expected Parsed but was $r", r is ParseResult.Parsed)
        return (r as ParseResult.Parsed).transaction
    }

    private fun ksh(s: String) = Money.parse(s)!!

    @Test fun `send money reads amount, fee, phone, time and balance`() {
        val t = parsed("QAB1CD2EF3 Confirmed. Ksh1,500.00 sent to JOHN DOE 0712345678 on 5/1/23 at 7:45 PM. New M-PESA balance is Ksh3,210.50. Transaction cost, Ksh23.00. Amount you can transact within the day is 498,500.00.")
        assertEquals(TransactionKind.SEND_MONEY, t.kind)
        assertEquals("QAB1CD2EF3", t.receiptCode)
        assertEquals("QAB1CD2EF3/TX", t.key)
        assertEquals(ksh("1500"), t.amount)
        assertEquals(ksh("23"), t.fee)
        assertEquals(ksh("3210.50"), t.balanceAfter)
        assertEquals("JOHN DOE", t.counterparty?.name)
        assertEquals("0712345678", t.counterparty?.phone)
        assertEquals(LocalDateTime.of(2023, 1, 5, 19, 45), t.occurredAt)
    }

    @Test fun `masked phone numbers still count as send money`() {
        val t = parsed("RCD4EF5GH6 Confirmed. Ksh700.00 sent to BRIAN KAMAU 0712***678 on 19/12/26 at 9:05 AM. New M-PESA balance is Ksh900.00. Transaction cost, Ksh13.00.")
        assertEquals(TransactionKind.SEND_MONEY, t.kind)
        assertEquals("0712***678", t.counterparty?.phone)
    }

    @Test fun `transfer to a name without a phone is Pochi la Biashara`() {
        val t = parsed("SBC2DE3FG4 Confirmed. Ksh200.00 sent to MAMA MBOGA SHOP on 6/1/23 at 8:00 AM. New M-PESA balance is Ksh3,010.50. Transaction cost, Ksh7.00.")
        assertEquals(TransactionKind.POCHI, t.kind)
        assertEquals(ksh("7"), t.fee)
        assertNull(t.counterparty?.phone)
    }

    @Test fun `paybill keeps the account and a stated non-zero fee`() {
        val t = parsed("SBD3EF4GH5 Confirmed. Ksh1,000.00 sent to KPLC PREPAID for account 12345678901 on 7/1/23 at 1:10 PM New M-PESA balance is Ksh2,010.50. Transaction cost, Ksh5.00.")
        assertEquals(TransactionKind.PAYBILL, t.kind)
        assertEquals("KPLC PREPAID", t.counterparty?.name)
        assertEquals("12345678901", t.counterparty?.account)
        assertEquals(ksh("5"), t.fee)
    }

    @Test fun `buy goods reads a till that charges a fee`() {
        val t = parsed("SBE4FG5HI6 Confirmed. Ksh350.00 paid to NAIVAS SUPERMARKET. on 8/1/23 at 6:30 PM.New M-PESA balance is Ksh1,660.50. Transaction cost, Ksh2.00.")
        assertEquals(TransactionKind.BUY_GOODS, t.kind)
        assertEquals("NAIVAS SUPERMARKET", t.counterparty?.name)
        assertEquals(ksh("2"), t.fee)
    }

    @Test fun `agent withdrawal with the date before the amount`() {
        val t = parsed("SBF5GH6IJ7 Confirmed.on 9/1/23 at 10:01 AMWithdraw Ksh5,000.00 from 123456 - JANE AGENCIES Kasarani New M-PESA balance is Ksh660.50. Transaction cost, Ksh67.00. Amount you can transact within the day is 495,000.00.")
        assertEquals(TransactionKind.WITHDRAW, t.kind)
        assertEquals(ksh("5000"), t.amount)
        assertEquals(ksh("67"), t.fee)
        assertEquals("123456", t.counterparty?.number)
        assertEquals(LocalDateTime.of(2023, 1, 9, 10, 1), t.occurredAt)
    }

    @Test fun `received money has no fee`() {
        val t = parsed("SBG6HI7JK8 Confirmed.You have received Ksh2,500.00 from MARY WANJIKU 0722000000 on 10/1/23 at 3:15 PM New M-PESA balance is Ksh3,160.50.")
        assertEquals(TransactionKind.RECEIVED, t.kind)
        assertNull(t.fee)
        assertEquals("MARY WANJIKU", t.counterparty?.name)
    }

    @Test fun `airtime purchase`() {
        val t = parsed("SBH7IJ8KL9 confirmed.You bought Ksh100.00 of airtime on 11/1/23 at 8:20 AM.New M-PESA balance is Ksh3,060.50. Transaction cost, Ksh0.00.")
        assertEquals(TransactionKind.AIRTIME, t.kind)
        assertEquals(Money.ZERO, t.fee)
    }

    @Test fun `M-Shwari transfers are savings, not spending`() {
        val into = parsed("SBI8JK9LM0 Confirmed.Ksh500.00 transferred to M-Shwari account on 12/1/23 at 9:00 PM. M-PESA balance is Ksh2,560.50 .New M-Shwari saving account balance is Ksh1,500.00. Transaction cost Ksh.0.00")
        assertEquals(TransactionKind.SAVINGS_IN, into.kind)
        assertEquals(Money.ZERO, into.fee)
        val out = parsed("SBJ9KL0MN1 Confirmed.Ksh300.00 transferred from M-Shwari account on 13/1/23 at 7:00 AM. M-Shwari balance is Ksh1,200.00 .M-PESA balance is Ksh2,860.50 .Transaction cost Ksh.0.00")
        assertEquals(TransactionKind.SAVINGS_OUT, out.kind)
    }

    @Test fun `Fuliza draw shares the transfer's code but gets its own key`() {
        val t = parsed("QAB1CD2EF3 Confirmed. Fuliza M-PESA amount is Ksh 150.00. Access Fee charged Ksh 1.50. Total Fuliza M-PESA outstanding amount is Ksh 151.50 due on 05/02/23. To check daily charges, Dial *234*0#OK Select Query Charges")
        assertEquals(TransactionKind.FULIZA_DRAW, t.kind)
        assertEquals("QAB1CD2EF3/FZ", t.key)
        assertEquals(ksh("150"), t.amount)
        assertEquals(ksh("1.50"), t.fuliza?.accessFee)
        assertEquals(ksh("151.50"), t.fuliza?.outstandingAfter)
        assertEquals(LocalDate.of(2023, 2, 5), t.fuliza?.dueDate)
    }

    @Test fun `Fuliza repayment without a code is keyed by its SMS`() {
        val t = parsed("Ksh 151.50 from your M-PESA has been used to fully pay your outstanding Fuliza M-PESA. Available Fuliza M-PESA limit is Ksh 2,000.00. M-PESA balance is Ksh848.50.")
        assertEquals(TransactionKind.FULIZA_REPAY, t.kind)
        assertTrue(t.key.startsWith("sms/"))
        assertTrue(t.fuliza!!.fullyRepaid)
    }

    @Test fun `partial Fuliza repayment`() {
        val t = parsed("Ksh 50.00 from your M-PESA has been used to partially pay your outstanding Fuliza M-PESA. Available Fuliza M-PESA limit is Ksh 1,900.00.")
        assertEquals(false, t.fuliza!!.fullyRepaid)
    }

    @Test fun `reversal points at the undone transaction`() {
        val t = parsed("SBK0LM1NO2 Confirmed. Reversal of transaction SBD3EF4GH5 has been successfully reversed on 14/1/23 at 11:11 AM and Ksh1,000.00 is credited to your M-PESA account. New M-PESA balance is Ksh3,860.50.")
        assertEquals(TransactionKind.REVERSAL, t.kind)
        assertEquals("SBD3EF4GH5", t.relatedReceipt)
        assertEquals("SBK0LM1NO2/RV", t.key)
    }

    @Test fun `failed attempts and balance checks are ignored`() {
        assertTrue(parse("Failed. You do not have enough money in your M-PESA account to send Ksh5,000.00.") is ParseResult.Ignored)
        assertTrue(parse("SBL1MN2OP3 Confirmed. Your account balance was: M-PESA Account : Ksh3,860.50 on 15/1/23 at 8:00 AM. Transaction cost, Ksh0.00.") is ParseResult.Ignored)
        assertTrue(parse("Get 2GB for Ksh99 today only. Dial *544#") is ParseResult.Ignored)
    }

    @Test fun `notices from the MPESA sender are not transactions`() {
        listOf(
            "Your M-PESA balance is low. Top up to keep transacting.",
            "Wrong PIN. You have 2 attempts remaining.",
            "You have entered an incorrect PIN. Your M-PESA PIN is locked. Dial *334# to unlock.",
            "SBN3OP4QR5 Confirmed. Your M-PESA PIN has been changed on 16/1/23 at 8:00 AM.",
            "Your M-PESA verification code is 482913. Do not share it.",
            "Confirmed. Your Fuliza M-PESA limit has been increased to Ksh 3,000.00.",
            "JOHN DOE has requested you to pay Ksh500.00. Confirm on your M-PESA menu.",
            "Transaction SBP5QR6ST7 was not successful. Please try again.",
            "Your request to send Ksh200.00 has been cancelled.",
            "Safaricom will never ask for your PIN. Report fraud to 333.",
            "Confirmed. Congratulations, you have earned 20 Bonga points.",
        ).forEach { body ->
            assertTrue(body, parse(body) is ParseResult.Ignored)
        }
    }

    @Test fun `a real transaction mentioning a notice word is still read`() {
        val t = parsed("SBQ6RS7TU8 Confirmed. Ksh500.00 sent to JANE OFFER SHOP 0712345678 on 17/1/23 at 9:00 AM. New M-PESA balance is Ksh1,000.00. Transaction cost, Ksh7.00. Amount you can transact within the day is 499,500.00. Download M-PESA app.")
        assertEquals(TransactionKind.SEND_MONEY, t.kind)
    }

    @Test fun `unknown confirmed message is reported, not dropped`() {
        assertTrue(parse("SBM2NO3PQ4 Confirmed. Something new happened on 16/1/23 at 8:00 AM.") is ParseResult.Unrecognized)
    }

    @Test fun `sender check accepts MPESA spellings only`() {
        assertTrue(MpesaSender.matches("MPESA"))
        assertTrue(MpesaSender.matches("M-PESA"))
        assertTrue(!MpesaSender.matches("Safaricom"))
        assertTrue(!MpesaSender.matches(null))
    }
}

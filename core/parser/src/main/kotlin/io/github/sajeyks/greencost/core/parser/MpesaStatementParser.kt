package io.github.sajeyks.greencost.core.parser

import io.github.sajeyks.greencost.core.model.Counterparty
import io.github.sajeyks.greencost.core.model.DataSource
import io.github.sajeyks.greencost.core.model.FulizaDetails
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** What one statement contained. */
data class StatementParseResult(
    val transactions: List<Transaction>,
    /** Completed rows whose description matched no known type. */
    val notUnderstood: Int,
    /** True when the text had no statement rows at all (wrong file, or a scanned image). */
    val looksEmpty: Boolean,
)

/**
 * Reads the text of an M-Pesa statement PDF (columns: Receipt No · Completion Time · Details ·
 * Transaction Status · Paid In · Withdrawn · Balance). Charges are separate rows with the same
 * receipt code; they become the fee of their transaction, so keys line up with the SMS ones and
 * the merge rule never counts anything twice.
 */
class MpesaStatementParser {

    fun parse(text: String): StatementParseResult {
        val rows = rows(text)
        val completed = rows.filter { it.completed }
        val byReceipt = completed.groupBy { it.code }
        val out = mutableListOf<Transaction>()
        var unknown = 0
        for ((code, group) in byReceipt) {
            val charges = group.filter { it.isCharge }
            val mains = group - charges.toSet()
            val fulizaFee = charges.filter { it.details.contains("overdraft", true) || it.details.contains("od ", true) }
            val txFees = charges - fulizaFee.toSet()
            for (row in mains) {
                val kind = kindOf(row.details)
                if (kind == null) {
                    unknown++
                    continue
                }
                val fee = when {
                    !kind.movesMoneyOut && kind != TransactionKind.SAVINGS_IN && kind != TransactionKind.SAVINGS_OUT -> null
                    else -> txFees.fold(Money.ZERO) { acc, r -> acc + r.amount }
                }
                out += Transaction(
                    key = Transaction.keyFor(code, kind, null),
                    receiptCode = code,
                    kind = kind,
                    amount = row.amount,
                    fee = fee,
                    counterparty = counterpartyOf(kind, row.details),
                    occurredAt = row.time,
                    balanceAfter = row.balance,
                    sources = setOf(DataSource.PDF),
                    fuliza = when (kind) {
                        TransactionKind.FULIZA_DRAW -> FulizaDetails(accessFee = fulizaFee.fold(Money.ZERO) { a, r -> a + r.amount }.takeIf { it.isPositive })
                        TransactionKind.FULIZA_REPAY -> FulizaDetails()
                        else -> null
                    },
                    rawText = row.raw,
                    smsId = null,
                    parserVersion = VERSION,
                )
            }
        }
        return StatementParseResult(out.sortedBy { it.occurredAt }, unknown, looksEmpty = rows.isEmpty())
    }

    private class Row(
        val code: String,
        val time: LocalDateTime,
        val details: String,
        val completed: Boolean,
        val amount: Money,
        val balance: Money?,
        val raw: String,
    ) {
        val isCharge: Boolean get() = CHARGE.containsMatchIn(details)
    }

    private fun rows(text: String): List<Row> {
        // Join wrapped lines onto the row they belong to.
        val records = mutableListOf<StringBuilder>()
        for (line in text.lines().map { it.trim() }) {
            if (line.isEmpty() || NOISE.containsMatchIn(line)) continue
            if (START.containsMatchIn(line)) records += StringBuilder(line) else records.lastOrNull()?.append(' ')?.append(line)
        }
        return records.mapNotNull { rowOf(it.toString().replace(Regex("""\s+"""), " ")) }
    }

    private fun rowOf(record: String): Row? {
        val m = ROW.find(record) ?: return null
        val (code, date, time, before, status, a1, a2, a3, after) = m.destructured
        val numbers = listOf(a1, a2, a3).filter { it.isNotEmpty() }
        // Last number is the balance; before it, either "paid in, withdrawn" or a single signed amount.
        val balance = numbers.last().let(::signed)
        val amounts = numbers.dropLast(1).map(::signed)
        val amount = when (amounts.size) {
            0 -> return null
            1 -> amounts[0]
            else -> amounts.firstOrNull { it.cents != 0L } ?: amounts[0]
        }
        val details = (before + " " + after).trim()
        return Row(
            code = code,
            time = LocalDateTime.parse("$date $time", TIME),
            details = details,
            completed = status.equals("Completed", true),
            amount = Money(kotlin.math.abs(amount.cents)),
            balance = balance,
            raw = record,
        )
    }

    private fun signed(s: String): Money = Money.parse(s.removePrefix("-"))!!.let { if (s.startsWith("-")) -it else it }

    private fun kindOf(d: String): TransactionKind? = when {
        d.contains("OverDraft of Credit Party", true) || d.contains("Fuliza M-Pesa", true) && d.contains("disburse", true) -> TransactionKind.FULIZA_DRAW
        d.contains("OD Loan Repayment", true) || d.contains("Overdraft Repayment", true) || d.contains("Fuliza", true) && d.contains("repay", true) -> TransactionKind.FULIZA_REPAY
        d.contains("Reversal", true) -> TransactionKind.REVERSAL
        // Money from another network (Airtel Money) arrives as "Offnet B2C Transfer by ...".
        d.contains("Offnet B2C", true) -> TransactionKind.RECEIVED
        // Money sent to another network: "Offnet C2B Transfer to 0733... - NAME". It carries a fee.
        d.contains("Offnet C2B", true) -> TransactionKind.SEND_MONEY
        d.contains("Small Business", true) -> TransactionKind.POCHI
        d.contains("Customer Transfer", true) || d.contains("Send Money", true) -> TransactionKind.SEND_MONEY
        d.contains("Merchant Payment", true) || d.contains("Buy Goods", true) -> TransactionKind.BUY_GOODS
        d.contains("Pay Bill", true) || d.contains("PayBill", true) -> TransactionKind.PAYBILL
        d.contains("Withdrawal", true) && (d.contains("Agent", true) || d.contains("ATM", true)) -> TransactionKind.WITHDRAW
        d.contains("M-Shwari Deposit", true) || d.contains("Transfer to M-Shwari", true) || d.contains("KCB M-PESA Deposit", true) -> TransactionKind.SAVINGS_IN
        d.contains("M-Shwari Withdraw", true) || d.contains("from M-Shwari", true) || d.contains("KCB M-PESA Withdraw", true) -> TransactionKind.SAVINGS_OUT
        d.contains("Airtime", true) || d.contains("Bundle", true) -> TransactionKind.AIRTIME
        d.contains("Deposit of Funds", true) || d.contains("Agent Deposit", true) -> TransactionKind.DEPOSIT
        d.contains("Funds received", true) || d.contains("Business Payment from", true) || d.contains("Promotion Payment", true) ||
            d.contains("Received from", true) || d.contains("Transfer from Bank", true) || d.contains("International Transfer From", true) ||
            d.contains("Salary Payment", true) -> TransactionKind.RECEIVED
        else -> null
    }

    /** "Customer Transfer to 2547******678 - JOHN DOE" -> name after the dash, number before it. */
    private fun counterpartyOf(kind: TransactionKind, d: String): Counterparty? {
        val tail = d.substringAfter(" to ", d.substringAfter(" from ", "")).ifBlank { return null }
        val parts = tail.split(" - ", limit = 2)
        val number = parts[0].trim().takeIf { it.any(Char::isDigit) }
        val rest = if (parts.size == 2) parts[1] else if (number == null) parts[0] else null
        val account = rest?.let { Regex("""Acc\.?\s*(\S+)""", RegexOption.IGNORE_CASE).find(it)?.groupValues?.get(1) }
        val name = rest?.replace(Regex("""\s*Acc\.?\s*\S+""", RegexOption.IGNORE_CASE), "")?.trim()?.ifBlank { null }
        return when (kind) {
            TransactionKind.SEND_MONEY, TransactionKind.RECEIVED -> Counterparty(name = name, phone = number)
            else -> Counterparty(name = name, number = number, account = account)
        }
    }

    companion object {
        /** Bump when the reading changes, like the SMS parser. */
        const val VERSION = 2

        private val TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        private val START = Regex("""^[A-Z0-9]{10}\s+\d{4}-\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}""")
        private const val NUM = """-?[\d,]+\.\d{2}"""
        private val ROW = Regex(
            """^([A-Z0-9]{10}) (\d{4}-\d{2}-\d{2}) (\d{2}:\d{2}:\d{2}) (.*?)\s*\b(Completed|Failed|Cancelled|Expired|Reversed)\b\s*($NUM)\s*($NUM)?\s*($NUM)?(.*)$""",
            RegexOption.IGNORE_CASE,
        )
        private val CHARGE = Regex("""\bcharge\b|access fee""", RegexOption.IGNORE_CASE)
        private val NOISE = Regex("""^(Page \d+ of \d+|Receipt No|Completion Time|Disclaimer|M-PESA STATEMENT|Customer Name|Mobile Number|Email Address|Statement Period|Request Date|SUMMARY|DETAILED STATEMENT|TRANSACTION TYPE|PAID IN|TOTAL)""", RegexOption.IGNORE_CASE)
    }
}

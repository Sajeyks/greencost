package io.github.sajeyks.greencost.core.data

import io.github.sajeyks.greencost.core.model.DataSource
import io.github.sajeyks.greencost.core.model.Transaction
import java.time.format.DateTimeFormatter

/** "Export fees as CSV": one row per transaction, amounts in shillings, opens in any spreadsheet. */
object TransactionCsv {
    val HEADER = listOf(
        "date", "time", "receipt", "type", "category", "counterparty", "amount_ksh", "fee_ksh",
        "fee_estimated", "fuliza_access_fee_ksh", "balance_after_ksh", "source",
    )
    private val date = DateTimeFormatter.ISO_LOCAL_DATE
    private val time = DateTimeFormatter.ofPattern("HH:mm")

    fun write(transactions: List<Transaction>, out: Appendable) {
        out.append(HEADER.joinToString(",")).append("\r\n")
        transactions.sortedBy { it.occurredAt }.forEach { t ->
            val row = listOf(
                t.occurredAt.format(date),
                t.occurredAt.format(time),
                t.receiptCode.orEmpty(),
                t.kind.name.lowercase(),
                t.kind.category.name.lowercase(),
                t.counterparty?.name ?: t.counterparty?.number.orEmpty(),
                t.amount.shillings.toPlainString(),
                t.fee?.shillings?.toPlainString().orEmpty(),
                if (t.feeEstimated) "yes" else "no",
                t.fuliza?.accessFee?.shillings?.toPlainString().orEmpty(),
                t.balanceAfter?.shillings?.toPlainString().orEmpty(),
                t.sources.sortedBy { it.bit }.joinToString("+") { if (it == DataSource.SMS) "sms" else "pdf" },
            )
            out.append(row.joinToString(",", transform = ::escape)).append("\r\n")
        }
    }

    /** RFC 4180 quoting, and a leading quote mark against spreadsheet formula injection. */
    internal fun escape(value: String): String {
        val safe = if (value.firstOrNull() in setOf('=', '+', '-', '@') && value.toBigDecimalOrNull() == null) "'$value" else value
        return if (safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
    }
}

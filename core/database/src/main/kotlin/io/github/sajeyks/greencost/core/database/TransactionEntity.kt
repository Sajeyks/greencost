package io.github.sajeyks.greencost.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.sajeyks.greencost.core.model.Counterparty
import io.github.sajeyks.greencost.core.model.DataSource
import io.github.sajeyks.greencost.core.model.FulizaDetails
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import java.time.LocalDate
import java.time.LocalDateTime

@Entity(
    tableName = "transactions",
    indices = [Index("occurredAt"), Index("receiptCode"), Index("kind")],
)
data class TransactionEntity(
    @PrimaryKey val key: String,
    val receiptCode: String?,
    val kind: String,
    val amountCents: Long,
    val feeCents: Long?,
    val feeEstimated: Boolean,
    val counterpartyName: String?,
    val counterpartyPhone: String?,
    val counterpartyNumber: String?,
    val counterpartyAccount: String?,
    /** ISO local date-time in Nairobi time; sorts correctly as text. */
    val occurredAt: String,
    val balanceAfterCents: Long?,
    val sourceBits: Int,
    val fulizaAccessFeeCents: Long?,
    val fulizaOutstandingCents: Long?,
    val fulizaDueDate: String?,
    val fulizaFullyRepaid: Boolean,
    val relatedReceipt: String?,
    val rawText: String?,
    val smsId: Long?,
    val parserVersion: Int,
)

fun TransactionEntity.toModel() = Transaction(
    key = key,
    receiptCode = receiptCode,
    kind = TransactionKind.valueOf(kind),
    amount = Money(amountCents),
    fee = feeCents?.let(::Money),
    feeEstimated = feeEstimated,
    counterparty = if (listOf(counterpartyName, counterpartyPhone, counterpartyNumber, counterpartyAccount).all { it == null }) null
    else Counterparty(counterpartyName, counterpartyPhone, counterpartyNumber, counterpartyAccount),
    occurredAt = LocalDateTime.parse(occurredAt),
    balanceAfter = balanceAfterCents?.let(::Money),
    sources = DataSource.fromBits(sourceBits),
    fuliza = if (kind == TransactionKind.FULIZA_DRAW.name || kind == TransactionKind.FULIZA_REPAY.name) FulizaDetails(
        accessFee = fulizaAccessFeeCents?.let(::Money),
        outstandingAfter = fulizaOutstandingCents?.let(::Money),
        dueDate = fulizaDueDate?.let(LocalDate::parse),
        fullyRepaid = fulizaFullyRepaid,
    ) else null,
    relatedReceipt = relatedReceipt,
    rawText = rawText,
    smsId = smsId,
    parserVersion = parserVersion,
)

fun Transaction.toEntity() = TransactionEntity(
    key = key,
    receiptCode = receiptCode,
    kind = kind.name,
    amountCents = amount.cents,
    feeCents = fee?.cents,
    feeEstimated = feeEstimated,
    counterpartyName = counterparty?.name,
    counterpartyPhone = counterparty?.phone,
    counterpartyNumber = counterparty?.number,
    counterpartyAccount = counterparty?.account,
    occurredAt = occurredAt.toString(),
    balanceAfterCents = balanceAfter?.cents,
    sourceBits = DataSource.toBits(sources),
    fulizaAccessFeeCents = fuliza?.accessFee?.cents,
    fulizaOutstandingCents = fuliza?.outstandingAfter?.cents,
    fulizaDueDate = fuliza?.dueDate?.toString(),
    fulizaFullyRepaid = fuliza?.fullyRepaid ?: false,
    relatedReceipt = relatedReceipt,
    rawText = rawText,
    smsId = smsId,
    parserVersion = parserVersion,
)

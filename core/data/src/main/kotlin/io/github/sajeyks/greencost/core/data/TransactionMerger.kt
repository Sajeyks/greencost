package io.github.sajeyks.greencost.core.data

import io.github.sajeyks.greencost.core.model.DataSource
import io.github.sajeyks.greencost.core.model.Transaction

/**
 * The one merge rule for every way a transaction can arrive twice: rescans, live tracking,
 * overlapping statements. Same key = same transaction, never counted twice.
 */
object TransactionMerger {

    sealed interface Outcome {
        val result: Transaction
        data class Added(override val result: Transaction) : Outcome
        data class Unchanged(override val result: Transaction) : Outcome
        data class Merged(override val result: Transaction) : Outcome
        /** Amount or fee disagreed; the statement's figure was kept. */
        data class Conflict(override val result: Transaction) : Outcome
    }

    fun merge(existing: Transaction?, incoming: Transaction): Outcome {
        if (existing == null) return Outcome.Added(incoming)
        require(existing.key == incoming.key) { "merge needs the same key" }

        // Same SMS read again by a newer parser: take the new reading, but keep a statement's type.
        if (existing.smsId != null && existing.smsId == incoming.smsId && incoming.parserVersion > existing.parserVersion) {
            val kind = if (DataSource.PDF in existing.sources) existing.kind else incoming.kind
            return Outcome.Merged(incoming.copy(kind = kind, sources = existing.sources + incoming.sources))
        }

        val amountsDiffer = existing.amount != incoming.amount
        val feesDiffer = existing.fee != null && incoming.fee != null && !existing.feeEstimated &&
            !incoming.feeEstimated && existing.fee != incoming.fee
        val incomingIsOfficial = DataSource.PDF in incoming.sources && DataSource.PDF !in existing.sources

        val fee = when {
            existing.fee == null -> incoming.fee
            existing.feeEstimated && incoming.fee != null && !incoming.feeEstimated -> incoming.fee
            feesDiffer && incomingIsOfficial -> incoming.fee
            else -> existing.fee
        }
        val merged = existing.copy(
            // A statement names the type exactly (an SMS can't tell Pochi from a person).
            kind = if (incomingIsOfficial) incoming.kind else existing.kind,
            amount = if (amountsDiffer && incomingIsOfficial) incoming.amount else existing.amount,
            fee = fee,
            feeEstimated = if (fee == existing.fee) existing.feeEstimated else incoming.feeEstimated,
            counterparty = existing.counterparty?.let { e ->
                val i = incoming.counterparty
                e.copy(
                    name = e.name ?: i?.name,
                    phone = e.phone ?: i?.phone,
                    number = e.number ?: i?.number,
                    account = e.account ?: i?.account,
                )
            } ?: incoming.counterparty,
            balanceAfter = existing.balanceAfter ?: incoming.balanceAfter,
            fuliza = existing.fuliza ?: incoming.fuliza,
            relatedReceipt = existing.relatedReceipt ?: incoming.relatedReceipt,
            rawText = existing.rawText ?: incoming.rawText,
            smsId = existing.smsId ?: incoming.smsId,
            sources = existing.sources + incoming.sources,
        )
        return when {
            amountsDiffer || feesDiffer -> Outcome.Conflict(merged)
            merged == existing -> Outcome.Unchanged(existing)
            else -> Outcome.Merged(merged)
        }
    }
}

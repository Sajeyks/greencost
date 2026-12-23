package io.github.sajeyks.greencost.core.data

import io.github.sajeyks.greencost.core.database.TransactionDao
import io.github.sajeyks.greencost.core.database.StatementImportEntity
import io.github.sajeyks.greencost.core.database.UnrecognizedMessageEntity
import io.github.sajeyks.greencost.core.database.toEntity
import io.github.sajeyks.greencost.core.database.toModel
import io.github.sajeyks.greencost.core.insights.FeeEstimator
import io.github.sajeyks.greencost.core.insights.FeeSummary
import io.github.sajeyks.greencost.core.model.ImportResult
import io.github.sajeyks.greencost.core.model.MessageLabel
import io.github.sajeyks.greencost.core.model.UnknownMessage
import io.github.sajeyks.greencost.core.model.RawMessage
import io.github.sajeyks.greencost.core.model.StatementImport
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.parser.MpesaSender
import io.github.sajeyks.greencost.core.parser.MpesaSmsParser
import io.github.sajeyks.greencost.core.parser.ParseResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** The single way transactions get in and out of the store. */
@Singleton
class TransactionRepository @Inject constructor(
    private val dao: TransactionDao,
    private val parser: MpesaSmsParser,
) {
    /** Everything stored, with unstated fees estimated from the user's own history (marked as such). */
    val transactions: Flow<List<Transaction>> =
        dao.observeAll().map { rows -> FeeEstimator.fill(rows.map { it.toModel() }) }.flowOn(Dispatchers.Default)

    val summary: Flow<FeeSummary> =
        transactions.map(FeeSummary::of).distinctUntilChanged().flowOn(Dispatchers.Default)

    val transactionCount: Flow<Int> = dao.observeCount()

    /** Messages not understood that are still in play (not dismissed as "not a transaction"). */
    val unknownMessages: Flow<List<UnknownMessage>> = dao.observeUnrecognized()
        .map { rows -> rows.map { it.toModel() }.filter { it.status != UnknownMessage.Status.DISMISSED } }
        .flowOn(Dispatchers.Default)

    val unrecognizedCount: Flow<Int> = unknownMessages.map { it.size }.distinctUntilChanged()

    suspend fun markUnknown(smsId: Long, status: UnknownMessage.Status, label: MessageLabel?) =
        dao.setUnrecognizedStatus(smsId, status.name, label?.name)

    /** Parses a batch of SMS and merges it in. Returns what changed plus the parsed transactions. */
    suspend fun ingestSms(messages: List<RawMessage>): Pair<ImportResult, List<Transaction>> {
        val parsed = LinkedHashMap<String, Transaction>()
        val unrecognized = mutableListOf<UnrecognizedMessageEntity>()
        val understoodSmsIds = mutableListOf<Long>()
        var read = 0
        for (message in messages) {
            if (!MpesaSender.matches(message.sender)) continue
            read++
            when (val r = parser.parse(message)) {
                is ParseResult.Parsed -> {
                    val prev = parsed[r.transaction.key]
                    parsed[r.transaction.key] = TransactionMerger.merge(prev, r.transaction).result
                    understoodSmsIds += message.id
                }
                is ParseResult.Unrecognized -> unrecognized += UnrecognizedMessageEntity(
                    smsId = message.id,
                    body = message.body,
                    receivedAtEpochMillis = message.receivedAt.toEpochMilli(),
                    reason = r.reason,
                    parserVersion = MpesaSmsParser.VERSION,
                )
                // Ignored now (e.g. a notice a newer parser recognises) clears any older "not understood".
                is ParseResult.Ignored -> understoodSmsIds += message.id
            }
        }
        val result = store(parsed.values.toList()).copy(read = read, notUnderstood = unrecognized.size)
        if (unrecognized.isNotEmpty()) dao.insertUnrecognized(unrecognized)
        if (understoodSmsIds.isNotEmpty()) dao.deleteUnrecognized(understoodSmsIds)
        return result to parsed.values.toList()
    }

    /** Merges already-parsed transactions (from SMS or a statement) by key. */
    suspend fun store(incoming: List<Transaction>): ImportResult {
        if (incoming.isEmpty()) return ImportResult.EMPTY
        val existing = incoming.map { it.key }.chunked(500)
            .flatMap { dao.byKeys(it) }
            .associate { it.key to it.toModel() }
        var added = 0
        var merged = 0
        var conflicts = 0
        val toWrite = mutableListOf<Transaction>()
        for (incomingTx in incoming) {
            val known = existing[incomingTx.key]
            // No shared key: try the same event recorded without a code on one side (Fuliza repayment SMS).
            val loose = if (known == null) looseMatch(incomingTx) else null
            val tx = if (loose != null) incomingTx.copy(key = loose.key) else incomingTx
            when (val o = TransactionMerger.merge(known ?: loose, if (loose != null) tx.copy(receiptCode = tx.receiptCode ?: loose.receiptCode) else tx)) {
                is TransactionMerger.Outcome.Added -> { added++; toWrite += o.result }
                is TransactionMerger.Outcome.Merged -> { merged++; toWrite += o.result }
                is TransactionMerger.Outcome.Conflict -> { conflicts++; toWrite += o.result }
                is TransactionMerger.Outcome.Unchanged -> Unit
            }
        }
        if (toWrite.isNotEmpty()) dao.upsert(toWrite.map { it.toEntity() })
        return ImportResult(read = incoming.size, added = added, merged = merged, conflicts = conflicts, notUnderstood = 0)
    }

    /**
     * The same event from the other source when only one side has a receipt code: same kind and
     * amount within [LOOSE_WINDOW_MINUTES], and exactly one side from SMS-without-code.
     */
    private suspend fun looseMatch(tx: Transaction): Transaction? {
        val window = java.time.Duration.ofMinutes(LOOSE_WINDOW_MINUTES)
        val candidates = dao.looseMatches(
            kind = tx.kind.name,
            amountCents = tx.amount.cents,
            from = tx.occurredAt.minus(window).toString(),
            to = tx.occurredAt.plus(window).toString(),
        ).map { it.toModel() }
        return candidates.filter { c ->
            (c.receiptCode == null) != (tx.receiptCode == null) && c.sources != tx.sources
        }.minByOrNull { java.time.Duration.between(it.occurredAt, tx.occurredAt).abs() }
    }

    suspend fun deleteAll() {
        dao.deleteAllTransactions()
        dao.deleteAllUnrecognized()
        dao.deleteAllStatementImports()
    }

    val statementImports: Flow<List<StatementImport>> = dao.observeStatementImports().map { rows ->
        rows.map {
            StatementImport(
                fileName = it.fileName,
                importedAt = Instant.ofEpochMilli(it.importedAtEpochMillis),
                firstDate = it.firstDate?.let(LocalDate::parse),
                lastDate = it.lastDate?.let(LocalDate::parse),
                result = ImportResult(it.rows, it.added, it.merged, it.conflicts, 0),
            )
        }
    }

    /** Stores a parsed statement and records the import. */
    suspend fun importStatement(fileName: String, transactions: List<Transaction>, notUnderstood: Int): ImportResult {
        val result = store(transactions).copy(read = transactions.size, notUnderstood = notUnderstood)
        val dates = transactions.map { it.occurredAt.toLocalDate() }
        dao.insertStatementImport(
            StatementImportEntity(
                fileName = fileName,
                importedAtEpochMillis = System.currentTimeMillis(),
                firstDate = dates.minOrNull()?.toString(),
                lastDate = dates.maxOrNull()?.toString(),
                rows = transactions.size,
                added = result.added,
                merged = result.merged,
                conflicts = result.conflicts,
            ),
        )
        return result
    }

    private companion object {
        const val LOOSE_WINDOW_MINUTES = 10L
    }
}

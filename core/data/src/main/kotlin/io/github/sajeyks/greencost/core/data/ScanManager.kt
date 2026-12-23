package io.github.sajeyks.greencost.core.data

import io.github.sajeyks.greencost.core.datastore.PreferencesDataSource
import io.github.sajeyks.greencost.core.model.FeeCategory
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.TransactionKind
import io.github.sajeyks.greencost.core.sms.SmsInbox
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Progress of reading the inbox, for the Scan screen. */
sealed interface ScanState {
    data object Idle : ScanState
    data object NoPermission : ScanState

    data class Scanning(
        val read: Int,
        val total: Int,
        val feesFound: Money,
        val transactionsFound: Int,
        /** The date the scan has reached (it reads oldest first). */
        val reachedDate: LocalDate?,
        val recent: List<Transaction>,
    ) : ScanState {
        val fraction: Float get() = if (total == 0) 0f else (read.toFloat() / total).coerceIn(0f, 1f)
    }

    data class Done(
        val mpesaMessages: Int,
        val allMessages: Int,
        val added: Int,
        val notUnderstood: Int,
    ) : ScanState

    data class Failed(val message: String) : ScanState
}

/**
 * Reads M-Pesa SMS into the store. Runs in the application scope so leaving the screen does not
 * stop it. Incremental: only messages newer than the last scan are read, unless [start] asks for all.
 */
@Singleton
class ScanManager @Inject constructor(
    private val inbox: SmsInbox,
    private val repository: TransactionRepository,
    private val preferences: PreferencesDataSource,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<ScanState>(ScanState.Idle)
    val state: StateFlow<ScanState> = _state.asStateFlow()
    private var job: Job? = null

    fun hasPermission(): Boolean = inbox.hasPermission()

    fun start(fromScratch: Boolean = false) {
        if (job?.isActive == true) return
        // Say so at once, so no one acts on the previous result while this one gets going.
        _state.value = ScanState.Scanning(0, 0, Money.ZERO, 0, null, emptyList())
        job = scope.launch { scanNow(fromScratch) }
    }

    /** Forgets the last result (after all data is deleted). A running scan is left alone. */
    fun clear() {
        if (job?.isActive != true) _state.value = ScanState.Idle
    }

    /** Runs a scan and returns when it is done. Used by background work; never runs two at once. */
    suspend fun scanNow(fromScratch: Boolean = false): ScanState = lock.withLock {
        if (!inbox.hasPermission()) {
            _state.value = ScanState.NoPermission
            return@withLock _state.value
        }
        runCatching { scan(fromScratch) }
            .onFailure { _state.value = ScanState.Failed(it.message ?: "Something went wrong while reading messages") }
        _state.value
    }

    private val lock = Mutex()

    private suspend fun scan(fromScratch: Boolean) {
        val after = if (fromScratch) 0L else preferences.preferences.first().lastScannedSmsMillis
        val total = inbox.countMpesa(after)
        var read = 0
        var added = 0
        var notUnderstood = 0
        var fees = Money.ZERO
        var found = 0
        var newest = after
        val recent = ArrayDeque<Transaction>()
        _state.value = ScanState.Scanning(0, total, Money.ZERO, 0, null, emptyList())

        inbox.readMpesa(after).collect { batch ->
            val (result, parsed) = repository.ingestSms(batch)
            read += batch.size
            added += result.added
            notUnderstood += result.notUnderstood
            found += parsed.size
            fees += parsed.filter { it.kind.category != FeeCategory.FULIZA && it.kind != TransactionKind.REVERSAL }
                .fold(Money.ZERO) { acc, t -> acc + t.feeOrZero }
            parsed.filter { it.kind.movesMoneyOut }.takeLast(3).forEach {
                recent.addFirst(it)
                while (recent.size > 3) recent.removeLast()
            }
            newest = maxOf(newest, batch.maxOf { it.receivedAt.toEpochMilli() })
            _state.value = ScanState.Scanning(
                read = read,
                total = total,
                feesFound = fees,
                transactionsFound = found,
                reachedDate = parsed.maxOfOrNull { it.occurredAt }?.toLocalDate(),
                recent = recent.toList(),
            )
        }
        preferences.setLastScannedSmsMillis(newest)
        _state.value = ScanState.Done(
            mpesaMessages = total,
            allMessages = if (total == 0) inbox.countAll() else total,
            added = added,
            notUnderstood = notUnderstood,
        )
    }
}

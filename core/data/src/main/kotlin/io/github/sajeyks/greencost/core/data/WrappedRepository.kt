package io.github.sajeyks.greencost.core.data

import io.github.sajeyks.greencost.core.insights.WrappedPeriod
import io.github.sajeyks.greencost.core.insights.WrappedReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** A Wrapped the user can open, as listed on Home. */
data class WrappedEntry(val period: WrappedPeriod, val inProgress: Boolean)

@Singleton
class WrappedRepository @Inject constructor(
    private val transactions: TransactionRepository,
    private val clock: Clock,
) {
    private fun today(): LocalDate = LocalDate.now(clock)

    fun report(period: WrappedPeriod): Flow<WrappedReport?> =
        transactions.transactions
            .map { WrappedReport.build(it, period, today()) }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    /** All-time first, then each unlocked year, newest first. */
    val available: Flow<List<WrappedEntry>> =
        transactions.transactions
            .map { all ->
                if (all.isEmpty()) return@map emptyList()
                val today = today()
                buildList {
                    add(WrappedEntry(WrappedPeriod.AllTime, inProgress = false))
                    WrappedReport.yearsWithData(all)
                        .filter { WrappedPeriod.isYearUnlocked(it, today) }
                        .forEach { add(WrappedEntry(WrappedPeriod.OfYear(it), inProgress = it == today.year)) }
                }
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
}

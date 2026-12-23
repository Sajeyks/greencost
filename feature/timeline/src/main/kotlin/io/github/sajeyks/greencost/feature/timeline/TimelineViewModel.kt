package io.github.sajeyks.greencost.feature.timeline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sajeyks.greencost.core.data.TransactionRepository
import io.github.sajeyks.greencost.core.data.WrappedRepository
import io.github.sajeyks.greencost.core.insights.BalanceGap
import io.github.sajeyks.greencost.core.insights.BalanceGaps
import io.github.sajeyks.greencost.core.insights.Timeline
import io.github.sajeyks.greencost.core.insights.WrappedPeriod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

sealed interface TimelineUiState {
    data object Loading : TimelineUiState
    data object Empty : TimelineUiState
    /** [latestWrapped] is the newest year whose Wrapped has opened, for the "Play" button. */
    /** [gaps] are stretches where the M-Pesa balance doesn't add up, newest first. */
    data class Ready(val timeline: Timeline, val latestWrapped: Int?, val gaps: List<BalanceGap> = emptyList()) : TimelineUiState
}

@HiltViewModel
class TimelineViewModel @Inject constructor(
    transactions: TransactionRepository,
    wrapped: WrappedRepository,
    clock: Clock,
) : ViewModel() {
    val state: StateFlow<TimelineUiState> = combine(transactions.transactions, wrapped.available) { all, entries ->
        val timeline = Timeline.build(all, LocalDate.now(clock)) ?: return@combine TimelineUiState.Empty
        val latest = entries.mapNotNull { (it.period as? WrappedPeriod.OfYear)?.year }.maxOrNull()
        TimelineUiState.Ready(timeline, latest, BalanceGaps.find(all).sortedByDescending { it.before })
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimelineUiState.Loading)
}

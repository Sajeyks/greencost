package io.github.sajeyks.greencost.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sajeyks.greencost.core.data.ScanManager
import io.github.sajeyks.greencost.core.data.ScanState
import io.github.sajeyks.greencost.core.data.TransactionRepository
import io.github.sajeyks.greencost.core.data.UserDataRepository
import io.github.sajeyks.greencost.core.insights.Dashboard
import io.github.sajeyks.greencost.core.insights.DashboardRange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

sealed interface InsightsUiState {
    data object Loading : InsightsUiState
    data class Empty(val refreshing: Boolean) : InsightsUiState
    data class Ready(
        val dashboard: Dashboard,
        val refreshing: Boolean,
        val showNotificationsNudge: Boolean,
        /** Records start less than a year ago: suggest a statement for the older fees. */
        val showStatementNudge: Boolean = false,
    ) : InsightsUiState
}

@HiltViewModel
class InsightsViewModel @Inject constructor(
    private val scanManager: ScanManager,
    private val userData: UserDataRepository,
    transactions: TransactionRepository,
    clock: Clock,
) : ViewModel() {
    private val range = MutableStateFlow(DashboardRange.DAYS_30)

    val state: StateFlow<InsightsUiState> = combine(
        transactions.transactions,
        range,
        scanManager.state,
        userData.preferences,
    ) { all, r, scan, prefs ->
        val refreshing = scan is ScanState.Scanning
        val today = LocalDate.now(clock)
        val dashboard = Dashboard.build(all, r, today)
        if (dashboard == null) {
            InsightsUiState.Empty(refreshing)
        } else {
            InsightsUiState.Ready(
                dashboard,
                refreshing,
                showNotificationsNudge = !prefs.notificationsNudgeDismissed,
                showStatementNudge = !prefs.statementNudgeDismissed && dashboard.trackingSince.isAfter(today.minusYears(1)),
            )
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightsUiState.Loading)

    fun selectRange(value: DashboardRange) {
        range.value = value
    }

    /** Picks up M-Pesa messages that arrived since the last read. */
    fun refresh() = scanManager.start(fromScratch = false)

    fun dismissNotificationsNudge() = viewModelScope.launch { userData.setNotificationsNudgeDismissed(true) }

    fun dismissStatementNudge() = viewModelScope.launch { userData.setStatementNudgeDismissed(true) }
}

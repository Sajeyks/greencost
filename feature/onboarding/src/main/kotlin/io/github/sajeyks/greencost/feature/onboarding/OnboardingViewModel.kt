package io.github.sajeyks.greencost.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sajeyks.greencost.core.data.ScanManager
import io.github.sajeyks.greencost.core.data.ScanState
import io.github.sajeyks.greencost.core.data.TransactionRepository
import io.github.sajeyks.greencost.core.data.UserDataRepository
import io.github.sajeyks.greencost.core.insights.FeeSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReadyUiState(
    val summary: FeeSummary,
    val transactions: Int,
    val notUnderstood: Int,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val scanManager: ScanManager,
    private val userData: UserDataRepository,
    transactions: TransactionRepository,
) : ViewModel() {

    val scanState: StateFlow<ScanState> = scanManager.state

    val ready: StateFlow<ReadyUiState?> = combine(
        transactions.summary,
        transactions.transactionCount,
        transactions.unrecognizedCount,
    ) { summary, count, unknown -> ReadyUiState(summary, count, unknown) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasPermission(): Boolean = scanManager.hasPermission()

    /** Reads the whole inbox. The first run always starts from the oldest message. */
    fun startScan() = scanManager.start(fromScratch = true)

    fun finish(then: () -> Unit) {
        viewModelScope.launch {
            userData.setOnboardingComplete(true)
            then()
        }
    }
}

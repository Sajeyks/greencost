package io.github.sajeyks.greencost.feature.transactions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sajeyks.greencost.core.data.TransactionRepository
import io.github.sajeyks.greencost.core.model.FeeCategory
import io.github.sajeyks.greencost.core.model.Money
import io.github.sajeyks.greencost.core.model.Transaction
import io.github.sajeyks.greencost.core.model.sumOfMoney
import io.github.sajeyks.greencost.feature.transactions.navigation.TransactionsRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth
import javax.inject.Inject

enum class TxFilter(val label: String) { ALL("All"), FEES("With fees"), FULIZA("Fuliza") }

data class MonthGroup(val month: YearMonth, val fees: Money, val items: List<Transaction>)

data class TransactionsUiState(
    val loading: Boolean = true,
    val month: YearMonth? = null,
    val filter: TxFilter = TxFilter.ALL,
    val groups: List<MonthGroup> = emptyList(),
)

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    repository: TransactionRepository,
) : ViewModel() {
    private val month = MutableStateFlow(savedStateHandle.toRoute<TransactionsRoute>().month?.let(YearMonth::parse))
    private val filter = MutableStateFlow(TxFilter.ALL)

    val state: StateFlow<TransactionsUiState> = combine(repository.transactions, month, filter) { all, m, f ->
        val shown = all.asSequence()
            .filter { m == null || YearMonth.from(it.occurredAt) == m }
            .filter {
                when (f) {
                    TxFilter.ALL -> true
                    TxFilter.FEES -> it.fee?.isPositive == true
                    TxFilter.FULIZA -> it.kind.category == FeeCategory.FULIZA
                }
            }
            .sortedByDescending { it.occurredAt }
            .toList()
        val groups = shown.groupBy { YearMonth.from(it.occurredAt) }.map { (ym, items) ->
            MonthGroup(ym, items.sumOfMoney { it.feeOrZero }, items)
        }
        TransactionsUiState(loading = false, month = m, filter = f, groups = groups)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionsUiState())

    fun setFilter(value: TxFilter) {
        filter.value = value
    }

    fun clearMonth() {
        month.value = null
    }
}

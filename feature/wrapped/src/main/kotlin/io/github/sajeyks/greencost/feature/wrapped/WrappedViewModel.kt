package io.github.sajeyks.greencost.feature.wrapped

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sajeyks.greencost.core.data.WrappedRepository
import io.github.sajeyks.greencost.core.insights.WrappedReport
import io.github.sajeyks.greencost.core.insights.WrappedStory
import io.github.sajeyks.greencost.feature.wrapped.navigation.WrappedRoute
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface WrappedUiState {
    data object Loading : WrappedUiState
    data object Empty : WrappedUiState
    data class Ready(val report: WrappedReport, val stories: List<WrappedStory>) : WrappedUiState
}

@HiltViewModel
class WrappedViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    repository: WrappedRepository,
) : ViewModel() {
    private val period = savedStateHandle.toRoute<WrappedRoute>().period

    val state: StateFlow<WrappedUiState> = repository.report(period)
        .map { report -> if (report == null) WrappedUiState.Empty else WrappedUiState.Ready(report, WrappedStory.listFor(report)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WrappedUiState.Loading)
}

package io.github.sajeyks.greencost.feature.wrapped

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sajeyks.greencost.core.data.WrappedEntry
import io.github.sajeyks.greencost.core.data.WrappedRepository
import io.github.sajeyks.greencost.core.insights.WrappedPeriod
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class WrappedHubState(
    val loading: Boolean,
    val entries: List<WrappedEntry>,
    /** This year's Wrapped is not open yet (it opens on 1 December). */
    val lockedYear: Int?,
)

@HiltViewModel
class WrappedHubViewModel @Inject constructor(repository: WrappedRepository, clock: Clock) : ViewModel() {
    val state: StateFlow<WrappedHubState> = repository.available.map { entries ->
        val today = LocalDate.now(clock)
        WrappedHubState(
            loading = false,
            entries = entries,
            lockedYear = today.year.takeIf { !WrappedPeriod.isYearUnlocked(it, today) && entries.isNotEmpty() },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WrappedHubState(true, emptyList(), null))
}

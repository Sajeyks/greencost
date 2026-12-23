package io.github.sajeyks.greencost

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sajeyks.greencost.core.data.UserDataRepository
import io.github.sajeyks.greencost.core.model.AppLink
import io.github.sajeyks.greencost.core.model.Appearance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface MainUiState {
    data object Loading : MainUiState
    data class Ready(val onboardingComplete: Boolean, val appearance: Appearance) : MainUiState
}

@HiltViewModel
class MainViewModel @Inject constructor(userData: UserDataRepository) : ViewModel() {
    val state: StateFlow<MainUiState> = userData.preferences
        .map { MainUiState.Ready(it.onboardingComplete, it.appearance) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MainUiState.Loading)

    private val _link = MutableStateFlow<AppLink?>(null)

    /** Where a tapped notification wants to go; cleared once followed. */
    val link: StateFlow<AppLink?> = _link.asStateFlow()

    fun open(link: AppLink?) {
        if (link != null) _link.value = link
    }

    fun linkHandled() {
        _link.value = null
    }
}

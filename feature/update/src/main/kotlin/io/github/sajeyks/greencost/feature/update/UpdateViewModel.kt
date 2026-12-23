package io.github.sajeyks.greencost.feature.update

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sajeyks.greencost.core.data.UserDataRepository
import io.github.sajeyks.greencost.core.updater.AvailableUpdate
import io.github.sajeyks.greencost.core.updater.UpdateState
import io.github.sajeyks.greencost.core.updater.Updater
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

data class UpdateUiState(
    val update: UpdateState = UpdateState.Idle,
    /** An update the user hasn't said "Later" to: the sheet opens by itself for it. */
    val offerOnItsOwn: Boolean = false,
    val installedVersion: String = "",
)

@HiltViewModel
class UpdateViewModel @Inject constructor(
    private val updater: Updater,
    userData: UserDataRepository,
) : ViewModel() {
    val state: StateFlow<UpdateUiState> = combine(updater.state, userData.preferences) { s, prefs ->
        val available = (s as? UpdateState.Available)?.update
        UpdateUiState(
            update = s,
            offerOnItsOwn = available != null && available.versionCode > prefs.dismissedUpdateVersionCode,
            installedVersion = updater.installedVersionName,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UpdateUiState(installedVersion = updater.installedVersionName))

    val releasesPage: String get() = updater.releasesPage

    init {
        // On opening the app, look again if the last check was over a day ago.
        viewModelScope.launch {
            if (!updater.enabled) return@launch
            val last = userData.preferences.first().lastUpdateCheckMillis
            if (System.currentTimeMillis() - last > TimeUnit.HOURS.toMillis(20)) updater.check()
        }
    }

    /** Opened from Settings or a notification: make sure there is something fresh to show. */
    fun onOpenRequested() {
        val s = updater.state.value
        if (updater.enabled && (s is UpdateState.Idle || s is UpdateState.UpToDate || (s is UpdateState.Failed && s.update == null))) {
            viewModelScope.launch { updater.check() }
        }
    }

    fun install(update: AvailableUpdate) = viewModelScope.launch { updater.downloadAndInstall(update) }

    fun later(update: AvailableUpdate?) = viewModelScope.launch { if (update != null) updater.dismiss(update) }

    fun allowInstallsIntent(): Intent = updater.installPermissionIntent()
}

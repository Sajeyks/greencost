package io.github.sajeyks.greencost.core.data

import io.github.sajeyks.greencost.core.datastore.PreferencesDataSource
import io.github.sajeyks.greencost.core.datastore.UserPreferences
import io.github.sajeyks.greencost.core.model.Appearance
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserDataRepository @Inject constructor(
    private val source: PreferencesDataSource,
) {
    val preferences: Flow<UserPreferences> = source.preferences

    suspend fun setOnboardingComplete(done: Boolean) {
        source.setOnboardingComplete(done)
    }
    suspend fun setAppearance(value: Appearance) {
        source.setAppearance(value)
    }
    suspend fun setLiveTracking(on: Boolean) {
        source.setLiveTracking(on)
    }
    suspend fun setHideAmounts(on: Boolean) {
        source.setHideAmounts(on)
    }
    suspend fun setMonthlyRecap(on: Boolean) {
        source.setMonthlyRecap(on)
    }
    suspend fun setNotificationsNudgeDismissed(done: Boolean) {
        source.setNotificationsNudgeDismissed(done)
    }

    suspend fun setStatementNudgeDismissed(done: Boolean) {
        source.setStatementNudgeDismissed(done)
    }
    suspend fun setDismissedUpdateVersionCode(code: Int) {
        source.setDismissedUpdateVersionCode(code)
    }
    /** Back to a fresh install: all preferences, including onboarding. */
    suspend fun reset() {
        source.clear()
    }
}

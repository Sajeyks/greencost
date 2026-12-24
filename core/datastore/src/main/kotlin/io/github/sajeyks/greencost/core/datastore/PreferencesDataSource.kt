package io.github.sajeyks.greencost.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.sajeyks.greencost.core.model.Appearance
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesDataSource @Inject constructor(
    private val store: DataStore<Preferences>,
) {
    val preferences: Flow<UserPreferences> = store.data.map { p ->
        UserPreferences(
            onboardingComplete = p[Keys.onboardingComplete] ?: false,
            appearance = p[Keys.appearance]?.let { runCatching { Appearance.valueOf(it) }.getOrNull() } ?: Appearance.SYSTEM,
            liveTracking = p[Keys.liveTracking] ?: true,
            monthlyRecap = p[Keys.monthlyRecap] ?: true,
            hideAmountsWhenSharing = p[Keys.hideAmounts] ?: false,
            lastScannedSmsMillis = p[Keys.lastScanned] ?: 0L,
            lastRecapMonth = p[Keys.lastRecapMonth],
            lastWrappedNotifiedYear = p[Keys.lastWrappedYear] ?: 0,
            lastUpdateCheckMillis = p[Keys.lastUpdateCheck] ?: 0L,
            dismissedUpdateVersionCode = p[Keys.dismissedUpdate] ?: 0,
            notificationsNudgeDismissed = p[Keys.nudgeDismissed] ?: false,
            statementNudgeDismissed = p[Keys.statementNudgeDismissed] ?: false,
        )
    }

    suspend fun setOnboardingComplete(done: Boolean) {
        store.edit { it[Keys.onboardingComplete] = done }
    }
    suspend fun setAppearance(value: Appearance) {
        store.edit { it[Keys.appearance] = value.name }
    }
    suspend fun setLiveTracking(on: Boolean) {
        store.edit { it[Keys.liveTracking] = on }
    }
    suspend fun setMonthlyRecap(on: Boolean) {
        store.edit { it[Keys.monthlyRecap] = on }
    }
    suspend fun setHideAmounts(on: Boolean) {
        store.edit { it[Keys.hideAmounts] = on }
    }
    suspend fun setLastScannedSmsMillis(millis: Long) {
        store.edit { it[Keys.lastScanned] = millis }
    }
    suspend fun setLastRecapMonth(month: String) {
        store.edit { it[Keys.lastRecapMonth] = month }
    }
    suspend fun setLastWrappedNotifiedYear(year: Int) {
        store.edit { it[Keys.lastWrappedYear] = year }
    }
    suspend fun setLastUpdateCheckMillis(millis: Long) {
        store.edit { it[Keys.lastUpdateCheck] = millis }
    }
    suspend fun setDismissedUpdateVersionCode(code: Int) {
        store.edit { it[Keys.dismissedUpdate] = code }
    }
    suspend fun setNotificationsNudgeDismissed(done: Boolean) {
        store.edit { it[Keys.nudgeDismissed] = done }
    }

    suspend fun setStatementNudgeDismissed(done: Boolean) {
        store.edit { it[Keys.statementNudgeDismissed] = done }
    }
    suspend fun clear() {
        store.edit { it.clear() }
    }

    private object Keys {
        val onboardingComplete = booleanPreferencesKey("onboarding_complete")
        val appearance = stringPreferencesKey("appearance")
        val liveTracking = booleanPreferencesKey("live_tracking")
        val monthlyRecap = booleanPreferencesKey("monthly_recap")
        val hideAmounts = booleanPreferencesKey("hide_amounts_when_sharing")
        val lastScanned = longPreferencesKey("last_scanned_sms_millis")
        val lastRecapMonth = stringPreferencesKey("last_recap_month")
        val lastWrappedYear = intPreferencesKey("last_wrapped_notified_year")
        val lastUpdateCheck = longPreferencesKey("last_update_check_millis")
        val dismissedUpdate = intPreferencesKey("dismissed_update_version_code")
        val nudgeDismissed = booleanPreferencesKey("notifications_nudge_dismissed")
        val statementNudgeDismissed = booleanPreferencesKey("statement_nudge_dismissed")
    }
}

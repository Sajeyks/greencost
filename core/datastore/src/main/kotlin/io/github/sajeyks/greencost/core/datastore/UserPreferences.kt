package io.github.sajeyks.greencost.core.datastore

import io.github.sajeyks.greencost.core.model.Appearance

data class UserPreferences(
    val onboardingComplete: Boolean = false,
    val appearance: Appearance = Appearance.SYSTEM,
    val liveTracking: Boolean = true,
    val monthlyRecap: Boolean = true,
    val hideAmountsWhenSharing: Boolean = false,
    /** Epoch millis of the newest SMS already read; the next scan starts after it. */
    val lastScannedSmsMillis: Long = 0L,
    /** "2026-11": the month whose recap was last sent, so it goes out once. */
    val lastRecapMonth: String? = null,
    /** The last year whose Wrapped-ready notification was sent. */
    val lastWrappedNotifiedYear: Int = 0,
    /** Epoch millis of the last update check. */
    val lastUpdateCheckMillis: Long = 0L,
    /** The update the user chose "Later" on; not offered again until a newer one appears. */
    val dismissedUpdateVersionCode: Int = 0,
    /** The notifications nudge on Insights was closed. */
    val notificationsNudgeDismissed: Boolean = false,
    /** The "add a statement" card on Insights, for short histories, was closed. */
    val statementNudgeDismissed: Boolean = false,
)

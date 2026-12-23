package io.github.sajeyks.greencost.core.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.github.sajeyks.greencost.core.data.ScanManager
import io.github.sajeyks.greencost.core.data.TransactionRepository
import io.github.sajeyks.greencost.core.data.UserDataRepository
import io.github.sajeyks.greencost.core.datastore.PreferencesDataSource
import io.github.sajeyks.greencost.core.insights.WrappedPeriod
import io.github.sajeyks.greencost.core.insights.WrappedReport
import io.github.sajeyks.greencost.core.model.AppLink
import io.github.sajeyks.greencost.core.notifications.Channel
import io.github.sajeyks.greencost.core.notifications.Notifier
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth

/** Once a day: catch up on SMS, send the monthly recap on/after the 1st, and the Wrapped nudge from 1 December. */
@HiltWorker
class DailyWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val scanManager: ScanManager,
    private val transactions: TransactionRepository,
    private val userData: UserDataRepository,
    private val preferences: PreferencesDataSource,
    private val notifier: Notifier,
    private val clock: Clock,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val prefs = userData.preferences.first()
        if (!prefs.onboardingComplete) return Result.success()
        if (prefs.liveTracking) scanManager.scanNow(fromScratch = false)
        val all = transactions.transactions.first()
        val today = LocalDate.now(clock)

        val lastMonth = YearMonth.from(today).minusMonths(1)
        if (prefs.monthlyRecap && prefs.lastRecapMonth != lastMonth.toString()) {
            Recap.of(all, lastMonth)?.let { recap ->
                notifier.post(Channel.RECAP, Notifier.ID_RECAP, recap.title, recap.text, AppLink.Insights)
            }
            preferences.setLastRecapMonth(lastMonth.toString())
        }

        val year = today.year
        if (WrappedPeriod.isYearUnlocked(year, today) && prefs.lastWrappedNotifiedYear < year &&
            WrappedReport.build(all, WrappedPeriod.OfYear(year), today) != null
        ) {
            notifier.post(
                Channel.WRAPPED,
                Notifier.ID_WRAPPED,
                "Your $year Wrapped is ready",
                "See what M-Pesa cost you this year, story by story. Made to share.",
                AppLink.Wrapped(year),
            )
            preferences.setLastWrappedNotifiedYear(year)
        }
        return Result.success()
    }
}

package io.github.sajeyks.greencost.core.sync

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** All background work GreenCost schedules. */
object SyncScheduler {
    private const val READ_NEW = "read-new-mpesa-sms"
    private const val DAILY = "daily-recap-and-wrapped"

    /** Called on every app start; safe to repeat. */
    fun scheduleDaily(context: Context) {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DAILY,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<DailyWorker>(1, TimeUnit.DAYS).build(),
        )
    }

    fun readNewMessages(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            READ_NEW,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            OneTimeWorkRequestBuilder<ReadNewMessagesWorker>()
                // The SMS provider can lag the broadcast by a moment.
                .setInitialDelay(3, TimeUnit.SECONDS)
                .build(),
        )
    }

    /** Runs the daily checks now (used after onboarding so a 1 December install still gets its nudge). */
    fun runDailyNow(context: Context) {
        WorkManager.getInstance(context).enqueue(
            OneTimeWorkRequestBuilder<DailyWorker>().setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST).build(),
        )
    }
}

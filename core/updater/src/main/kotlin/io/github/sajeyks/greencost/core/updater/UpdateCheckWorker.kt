package io.github.sajeyks.greencost.core.updater

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.github.sajeyks.greencost.core.datastore.PreferencesDataSource
import io.github.sajeyks.greencost.core.model.AppLink
import io.github.sajeyks.greencost.core.notifications.Channel
import io.github.sajeyks.greencost.core.notifications.Notifier
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/** Daily, on any network: look for a release and notify once per new version. */
@HiltWorker
class UpdateCheckWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val updater: Updater,
    private val preferences: PreferencesDataSource,
    private val notifier: Notifier,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!updater.enabled) return Result.success()
        val state = updater.check()
        val update = (state as? UpdateState.Available)?.update ?: return Result.success()
        if (update.versionCode > preferences.preferences.first().dismissedUpdateVersionCode) {
            notifier.post(
                Channel.UPDATES,
                Notifier.ID_UPDATE,
                "GreenCost ${update.versionName} is ready",
                update.notes.firstOrNull() ?: "Tap to see what's new and update.",
                AppLink.Update,
            )
        }
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "github-update-check",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<UpdateCheckWorker>(1, TimeUnit.DAYS)
                    .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
                    .build(),
            )
        }
    }
}

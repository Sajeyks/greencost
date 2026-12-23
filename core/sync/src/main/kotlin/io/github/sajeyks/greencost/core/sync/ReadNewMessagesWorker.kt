package io.github.sajeyks.greencost.core.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.github.sajeyks.greencost.core.data.ScanManager
import io.github.sajeyks.greencost.core.data.ScanState
import io.github.sajeyks.greencost.core.data.UserDataRepository
import kotlinx.coroutines.flow.first

@HiltWorker
class ReadNewMessagesWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val scanManager: ScanManager,
    private val userData: UserDataRepository,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val prefs = userData.preferences.first()
        if (!prefs.onboardingComplete || !prefs.liveTracking) return Result.success()
        return when (scanManager.scanNow(fromScratch = false)) {
            is ScanState.Failed -> Result.retry()
            else -> Result.success()
        }
    }
}

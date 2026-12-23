package io.github.sajeyks.greencost

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import io.github.sajeyks.greencost.core.notifications.Notifier
import io.github.sajeyks.greencost.core.sync.SyncScheduler
import io.github.sajeyks.greencost.core.updater.UpdateCheckWorker
import io.github.sajeyks.greencost.core.updater.UpdateConfig
import javax.inject.Inject

@HiltAndroidApp
class GreenCostApplication : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var notifier: Notifier
    @Inject lateinit var updateConfig: UpdateConfig

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        notifier.ensureChannels()
        // Both are unique work with KEEP: calling on every start never stacks duplicates.
        SyncScheduler.scheduleDaily(this)
        if (updateConfig.enabled) UpdateCheckWorker.schedule(this)
    }
}

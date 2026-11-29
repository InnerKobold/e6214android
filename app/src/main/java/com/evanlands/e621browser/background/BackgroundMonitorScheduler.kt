package com.evanlands.e621browser.background

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.evanlands.e621browser.data.storage.AppSettingsState
import java.util.concurrent.TimeUnit

object BackgroundMonitorScheduler {
    private const val UNIQUE_WORK_NAME = "e621_followed_monitor_work"

    fun syncSchedule(context: Context, settings: AppSettingsState) {
        val wm = WorkManager.getInstance(context)
        if (!settings.enableBackgroundMonitoring) {
            wm.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        val intervalMinutes = maxOf(15, settings.backgroundCheckIntervalMinutes).toLong()
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<E621MonitorWorker>(intervalMinutes, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        wm.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}

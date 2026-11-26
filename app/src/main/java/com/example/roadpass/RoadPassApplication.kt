package com.example.roadpass

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.example.roadpass.data.OfflineRecordRepository
import com.example.roadpass.work.WorkManagerScheduler
import com.example.roadpass.workers.DocumentStatusWorker
import com.example.roadpass.workers.SyncSeizureRecordsWorker

/**
 * Application class for RoadPass.
 * Initializes WorkManager tasks and Notification Channels on app startup.
 */
class RoadPassApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        createNotificationChannels()
        setupBackgroundWorkers()
    }

    private fun setupBackgroundWorkers() {
        val repository = OfflineRecordRepository(this)

        // Schedule periodic sync for offline records
        WorkManagerScheduler.schedulePeriodicSync(this, repeatIntervalHours = 6)

        // Schedule periodic status check if enabled
        if (repository.isBackgroundCheckEnabled()) {
            WorkManagerScheduler.schedulePeriodicStatusCheck(this, repeatIntervalHours = 12)
        }
    }

    private fun createNotificationChannels() {
        val notificationManager =
            getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        // Document Status Alerts Channel
        val statusChannel = NotificationChannel(
            DocumentStatusWorker.CHANNEL_ID,
            "Document Status Alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alerts and notifications regarding driver document status and seizures"
        }

        // Sync Notifications Channel
        val syncChannel = NotificationChannel(
            SyncSeizureRecordsWorker.CHANNEL_ID,
            "Data Sync Notifications",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Status updates for background data synchronization"
        }

        notificationManager.createNotificationChannel(statusChannel)
        notificationManager.createNotificationChannel(syncChannel)
    }
}

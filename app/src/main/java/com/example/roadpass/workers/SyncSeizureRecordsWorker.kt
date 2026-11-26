package com.example.roadpass.workers

import android.Manifest
import android.R
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.roadpass.data.OfflineRecordRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * WorkManager worker that uploads queued offline seizure records and status updates
 * to Firebase Firestore when a network connection is available.
 */
class SyncSeizureRecordsWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val CHANNEL_ID = "roadpass_sync_channel"
        const val NOTIFICATION_ID = 1002
        const val WORK_NAME_ONE_TIME = "sync_seizure_records_one_time"
        const val WORK_NAME_PERIODIC = "sync_seizure_records_periodic"
    }

    override suspend fun doWork(): Result {
        val repository = OfflineRecordRepository(appContext)
        val pendingRecords = repository.getPendingSeizureRecords().toMutableList()
        val pendingUpdates = repository.getPendingStatusUpdates().toMutableList()

        if (pendingRecords.isEmpty() && pendingUpdates.isEmpty()) {
            return Result.success(workDataOf("synced_count" to 0, "message" to "No pending records to sync"))
        }

        val db = FirebaseFirestore.getInstance()
        var syncedCount = 0
        val remainingRecords = mutableListOf<Map<String, Any?>>()
        val remainingUpdates = mutableListOf<Map<String, Any?>>()

        // Sync pending seizure records
        for (record in pendingRecords) {
            try {
                db.collection("seizureRecords").add(record).await()
                syncedCount++
            } catch (e: Exception) {
                e.printStackTrace()
                remainingRecords.add(record)
            }
        }

        // Sync pending status updates
        for (update in pendingUpdates) {
            val recordId = update["recordId"] as? String
            val newStatus = update["newStatus"] as? String
            val notes = update["notes"] as? String

            if (!recordId.isNullOrEmpty() && !newStatus.isNullOrEmpty()) {
                try {
                    val updateMap = mutableMapOf<String, Any>(
                        "status" to newStatus,
                        "updatedAt" to System.currentTimeMillis()
                    )
                    if (!notes.isNullOrEmpty()) {
                        updateMap["notes"] = notes
                    }
                    db.collection("seizureRecords").document(recordId).update(updateMap).await()
                    syncedCount++
                } catch (e: Exception) {
                    e.printStackTrace()
                    remainingUpdates.add(update)
                }
            }
        }

        // Save remaining items back to queue
        repository.saveSeizureQueue(remainingRecords)
        repository.savePendingStatusUpdates(remainingUpdates)
        repository.setLastSyncTimestamp()

        if (syncedCount > 0) {
            sendNotification(
                "Sync Complete",
                "Successfully uploaded $syncedCount pending record(s) and update(s) to server."
            )
        }

        return if (remainingRecords.isEmpty() && remainingUpdates.isEmpty()) {
            Result.success(workDataOf("synced_count" to syncedCount))
        } else {
            // Some items failed, retry later
            Result.retry()
        }
    }

    @SuppressLint("MissingPermission")
    private fun sendNotification(title: String, message: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPermission) return
        }

        val notificationManager =
            appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Sync Notifications",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Notifications for background data synchronization"
        }
        notificationManager.createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.stat_notify_sync)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}

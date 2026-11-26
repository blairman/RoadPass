package com.example.roadpass.workers

import android.Manifest
import android.R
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
 * WorkManager worker that periodically verifies driver document status and seizure records in the background.
 * Posts a notification if new seizure records or status updates are detected for the driver.
 */
class DocumentStatusWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val CHANNEL_ID = "roadpass_status_channel"
        const val NOTIFICATION_ID = 1001
        const val KEY_LICENSE_NUMBER = "license_number"
        const val WORK_NAME = "periodic_document_status_worker"
    }

    override suspend fun doWork(): Result {
        val repository = OfflineRecordRepository(appContext)

        if (!repository.isBackgroundCheckEnabled()) {
            return Result.success(workDataOf("reason" to "Background checks disabled by user"))
        }

        val licenseNumber: String? = inputData.getString(KEY_LICENSE_NUMBER)
            ?: repository.getSavedDriverLicense()

        if (licenseNumber.isNullOrBlank()) {
            return Result.success(workDataOf("reason" to "No licence number saved for monitoring"))
        }

        return try {
            val db = FirebaseFirestore.getInstance()
            val querySnapshot = db.collection("seizureRecords")
                .whereEqualTo("licenseNumber", licenseNumber.trim())
                .get()
                .await()

            val totalRecords = querySnapshot.size()
            val activeSeizures = querySnapshot.documents.filter { doc ->
                val status = doc.getString("status") ?: ""
                !status.equals("Resolved", ignoreCase = true) &&
                        !status.equals("Returned", ignoreCase = true)
            }

            if (totalRecords > 0) {
                val title = "RoadPass Document Alert"
                val message = if (activeSeizures.isNotEmpty()) {
                    "Notice: Found ${activeSeizures.size} active seizure record(s) for licence $licenseNumber."
                } else {
                    "Status update: All document records for licence $licenseNumber are resolved."
                }

                sendNotification(title, message)
            }

            Result.success(
                workDataOf(
                    "total_records" to totalRecords,
                    "active_seizures" to activeSeizures.size,
                    "license" to licenseNumber
                )
            )
        } catch (e: Exception) {
            e.printStackTrace()
            // Retry if it's a transient network failure
            Result.retry()
        }
    }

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
            "Document Status Alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifications for driver licence status and document updates"
        }
        notificationManager.createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}

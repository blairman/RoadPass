package com.example.roadpass.work

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.roadpass.data.OfflineRecordRepository
import com.example.roadpass.workers.DocumentStatusWorker
import com.example.roadpass.workers.SyncSeizureRecordsWorker
import java.util.concurrent.TimeUnit

/**
 * Scheduler helper for managing WorkManager background tasks in RoadPass.
 */
object WorkManagerScheduler {

    /**
     * Schedule periodic background verification of driver document status.
     */
    fun schedulePeriodicStatusCheck(
        context: Context,
        repeatIntervalHours: Long = 12,
        licenseNumber: String? = null
    ) {
        val repository = OfflineRecordRepository(context)
        if (licenseNumber != null) {
            repository.saveDriverLicense(licenseNumber)
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val inputData = licenseNumber?.let {
            workDataOf(DocumentStatusWorker.KEY_LICENSE_NUMBER to it)
        } ?: workDataOf()

        val statusCheckRequest = PeriodicWorkRequestBuilder<DocumentStatusWorker>(
            repeatIntervalHours, TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .setInputData(inputData)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DocumentStatusWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            statusCheckRequest
        )
    }

    /**
     * Cancel background document status checks.
     */
    fun cancelPeriodicStatusCheck(context: Context) {
        val repository = OfflineRecordRepository(context)
        repository.setBackgroundCheckEnabled(false)

        WorkManager.getInstance(context)
            .cancelUniqueWork(DocumentStatusWorker.WORK_NAME)
    }

    /**
     * Trigger an immediate background sync for queued offline seizure records and updates.
     */
    fun triggerImmediateSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncRequest = OneTimeWorkRequestBuilder<SyncSeizureRecordsWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                10,
                TimeUnit.SECONDS
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            SyncSeizureRecordsWorker.WORK_NAME_ONE_TIME,
            ExistingWorkPolicy.REPLACE,
            syncRequest
        )
    }

    /**
     * Schedule periodic background sync for offline records.
     */
    fun schedulePeriodicSync(context: Context, repeatIntervalHours: Long = 6) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodicSyncRequest = PeriodicWorkRequestBuilder<SyncSeizureRecordsWorker>(
            repeatIntervalHours, TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            SyncSeizureRecordsWorker.WORK_NAME_PERIODIC,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicSyncRequest
        )
    }

    /**
     * LiveData observer for one-time sync status.
     */
    fun getSyncWorkInfoLiveData(context: Context): LiveData<List<WorkInfo>> {
        return WorkManager.getInstance(context)
            .getWorkInfosForUniqueWorkLiveData(SyncSeizureRecordsWorker.WORK_NAME_ONE_TIME)
    }

    /**
     * LiveData observer for periodic status check status.
     */
    fun getStatusCheckWorkInfoLiveData(context: Context): LiveData<List<WorkInfo>> {
        return WorkManager.getInstance(context)
            .getWorkInfosForUniqueWorkLiveData(DocumentStatusWorker.WORK_NAME)
    }
}

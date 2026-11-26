package com.example.roadpass

import com.example.roadpass.workers.DocumentStatusWorker
import com.example.roadpass.workers.SyncSeizureRecordsWorker
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkManagerArchitectureTest {

    @Test
    fun documentStatusWorkerConstants_areCorrect() {
        assertEquals("roadpass_status_channel", DocumentStatusWorker.CHANNEL_ID)
        assertEquals("license_number", DocumentStatusWorker.KEY_LICENSE_NUMBER)
        assertEquals("periodic_document_status_worker", DocumentStatusWorker.WORK_NAME)
        assertEquals(1001, DocumentStatusWorker.NOTIFICATION_ID)
    }

    @Test
    fun syncSeizureRecordsWorkerConstants_areCorrect() {
        assertEquals("roadpass_sync_channel", SyncSeizureRecordsWorker.CHANNEL_ID)
        assertEquals("sync_seizure_records_one_time", SyncSeizureRecordsWorker.WORK_NAME_ONE_TIME)
        assertEquals("sync_seizure_records_periodic", SyncSeizureRecordsWorker.WORK_NAME_PERIODIC)
        assertEquals(1002, SyncSeizureRecordsWorker.NOTIFICATION_ID)
    }
}

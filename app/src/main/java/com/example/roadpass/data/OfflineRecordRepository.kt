package com.example.roadpass.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Repository for managing offline data, queued seizure records,
 * and user preferences for background WorkManager tasks.
 */
class OfflineRecordRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("roadpass_offline_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_PENDING_SEIZURES = "pending_seizures_json"
        private const val KEY_PENDING_UPDATES = "pending_updates_json"
        private const val KEY_DRIVER_LICENSE = "saved_driver_license"
        private const val KEY_LAST_SYNC_TIME = "last_sync_timestamp"
        private const val KEY_BACKGROUND_CHECK_ENABLED = "bg_check_enabled"
    }

    /**
     * Saves a seizure record to the offline queue to be synced by SyncSeizureRecordsWorker.
     */
    fun queuePendingSeizureRecord(record: Map<String, Any?>) {
        val currentQueue = getPendingSeizureRecords().toMutableList()
        currentQueue.add(record)
        saveSeizureQueue(currentQueue)
    }

    /**
     * Retrieves all pending seizure records waiting to be synced.
     */
    fun getPendingSeizureRecords(): List<Map<String, Any?>> {
        val jsonStr = prefs.getString(KEY_PENDING_SEIZURES, null) ?: return emptyList()
        return try {
            val jsonArray = JSONArray(jsonStr)
            val list = mutableListOf<Map<String, Any?>>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val map = mutableMapOf<String, Any?>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    map[key] = obj.opt(key)
                }
                list.add(map)
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Clears or updates the pending seizure records queue after sync.
     */
    fun saveSeizureQueue(records: List<Map<String, Any?>>) {
        try {
            val jsonArray = JSONArray()
            for (map in records) {
                val jsonObject = JSONObject()
                for ((key, value) in map) {
                    jsonObject.put(key, value ?: JSONObject.NULL)
                }
                jsonArray.put(jsonObject)
            }
            prefs.edit().putString(KEY_PENDING_SEIZURES, jsonArray.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Queue a status update for a seizure record.
     */
    fun queuePendingStatusUpdate(recordId: String, newStatus: String, notes: String) {
        val currentQueue = getPendingStatusUpdates().toMutableList()
        val updateMap = mapOf(
            "recordId" to recordId,
            "newStatus" to newStatus,
            "notes" to notes,
            "timestamp" to System.currentTimeMillis()
        )
        currentQueue.add(updateMap)
        savePendingStatusUpdates(currentQueue)
    }

    /**
     * Get pending status updates.
     */
    fun getPendingStatusUpdates(): List<Map<String, Any?>> {
        val jsonStr = prefs.getString(KEY_PENDING_UPDATES, null) ?: return emptyList()
        return try {
            val jsonArray = JSONArray(jsonStr)
            val list = mutableListOf<Map<String, Any?>>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val map = mutableMapOf<String, Any?>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    map[key] = obj.opt(key)
                }
                list.add(map)
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun savePendingStatusUpdates(updates: List<Map<String, Any?>>) {
        try {
            val jsonArray = JSONArray()
            for (map in updates) {
                val jsonObject = JSONObject()
                for ((key, value) in map) {
                    jsonObject.put(key, value ?: JSONObject.NULL)
                }
                jsonArray.put(jsonObject)
            }
            prefs.edit().putString(KEY_PENDING_UPDATES, jsonArray.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Save currently logged in or searched driver's licence number for background status monitoring.
     */
    fun saveDriverLicense(licenseNumber: String) {
        prefs.edit().putString(KEY_DRIVER_LICENSE, licenseNumber.trim()).apply()
    }

    /**
     * Get saved driver's licence number.
     */
    fun getSavedDriverLicense(): String? {
        return prefs.getString(KEY_DRIVER_LICENSE, null)
    }

    /**
     * Record last sync timestamp.
     */
    fun setLastSyncTimestamp(timestamp: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_SYNC_TIME, timestamp).apply()
    }

    fun getLastSyncTimestamp(): Long {
        return prefs.getLong(KEY_LAST_SYNC_TIME, 0L)
    }

    /**
     * Toggle background status check preference.
     */
    fun setBackgroundCheckEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BACKGROUND_CHECK_ENABLED, enabled).apply()
    }

    fun isBackgroundCheckEnabled(): Boolean {
        return prefs.getBoolean(KEY_BACKGROUND_CHECK_ENABLED, true)
    }
}

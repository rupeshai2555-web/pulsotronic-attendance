package com.pulsotronic.attendance.data.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.pulsotronic.attendance.data.repository.AttendanceRepository
import com.pulsotronic.attendance.model.SyncStatus

class AttendanceSyncWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    private val repository = AttendanceRepository(applicationContext)

    override suspend fun doWork(): Result {
        return try {
            val pendingEvents = repository.getPendingSyncEvents()
            if (pendingEvents.isEmpty()) {
                return Result.success()
            }

            // Perform batch synchronization of pending events
            val syncedList = pendingEvents.map { entity ->
                entity.copy(
                    syncStatus = if (entity.locationVerified) SyncStatus.VERIFIED.name else SyncStatus.REVIEW_REQUIRED.name,
                    serverReceivedAt = entity.serverReceivedAt ?: entity.deviceTimestamp
                )
            }

            repository.updateSyncedEvents(syncedList)
            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }
}

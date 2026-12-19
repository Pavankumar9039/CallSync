package com.callbridge.app.data.local

import kotlinx.coroutines.flow.Flow
import java.util.UUID

class CallEventRepository(private val dao: CallEventDao) {

    fun recentEvents(limit: Int = 20): Flow<List<CallEventEntity>> = dao.recentEvents(limit)

    fun unsynchronizedEvents(): Flow<List<CallEventEntity>> = dao.unsynchronizedEvents()

    suspend fun unsynchronizedEventsOnce(): List<CallEventEntity> = dao.unsynchronizedEventsOnce()

    suspend fun pendingCount(): Int = dao.unsynchronizedEventsOnce().size

    suspend fun count(): Int = dao.count()

    /**
     * Persists a screening event. Returns false when the eventId already exists
     * (unique index + INSERT IGNORE), so retries never duplicate rows.
     */
    suspend fun recordScreening(
        eventId: String = UUID.randomUUID().toString(),
        callerNumber: String?,
        callerName: String,
        eventTimestamp: Long,
        createdAt: Long = System.currentTimeMillis(),
    ): Boolean {
        val insertedRow = dao.insert(
            CallEventEntity(
                eventId = eventId,
                callerNumber = callerNumber,
                callerName = callerName,
                eventType = LocalEventType.SCREENING,
                eventTimestamp = eventTimestamp,
                syncStatus = LocalSyncStatus.PENDING,
                createdAt = createdAt,
            ),
        )
        return insertedRow != -1L
    }

    suspend fun markSynced(eventId: String): Boolean =
        dao.updateSyncStatus(eventId, LocalSyncStatus.SYNCED) > 0

    suspend fun markFailed(eventId: String): Boolean =
        dao.updateSyncStatus(eventId, LocalSyncStatus.FAILED) > 0

    suspend fun retryPending(eventId: String): Boolean =
        dao.updateSyncStatus(eventId, LocalSyncStatus.PENDING) > 0
}

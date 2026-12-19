package com.callbridge.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CallEventDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(event: CallEventEntity): Long

    @Query("SELECT * FROM call_events WHERE sync_status = 'PENDING' ORDER BY event_timestamp ASC")
    fun unsynchronizedEvents(): Flow<List<CallEventEntity>>

    @Query("SELECT * FROM call_events WHERE sync_status = 'PENDING' ORDER BY event_timestamp ASC")
    suspend fun unsynchronizedEventsOnce(): List<CallEventEntity>

    @Query("SELECT * FROM call_events ORDER BY event_timestamp DESC LIMIT :limit")
    fun recentEvents(limit: Int): Flow<List<CallEventEntity>>

    @Query("UPDATE call_events SET sync_status = :status WHERE event_id = :eventId")
    suspend fun updateSyncStatus(eventId: String, status: LocalSyncStatus): Int

    @Query("SELECT COUNT(*) FROM call_events")
    suspend fun count(): Int
}

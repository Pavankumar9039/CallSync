package com.callbridge.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class LocalEventType {
    SCREENING,
    STATUS,
}

enum class LocalSyncStatus {
    PENDING,
    SYNCED,
    FAILED,
}

@Entity(
    tableName = "call_events",
    indices = [Index(value = ["event_id"], unique = true)],
)
data class CallEventEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "event_id")
    val eventId: String,
    @ColumnInfo(name = "caller_number")
    val callerNumber: String?,
    @ColumnInfo(name = "caller_name")
    val callerName: String,
    @ColumnInfo(name = "event_type")
    val eventType: LocalEventType,
    @ColumnInfo(name = "event_timestamp")
    val eventTimestamp: Long,
    @ColumnInfo(name = "sync_status")
    val syncStatus: LocalSyncStatus,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
)

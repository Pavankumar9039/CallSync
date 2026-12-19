package com.callbridge.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration

class LocalCallEnumsConverters {

    @TypeConverter
    fun eventTypeToString(value: LocalEventType?): String? = value?.name

    @TypeConverter
    fun stringToEventType(value: String?): LocalEventType? =
        value?.let { LocalEventType.valueOf(it) }

    @TypeConverter
    fun syncStatusToString(value: LocalSyncStatus?): String? = value?.name

    @TypeConverter
    fun stringToSyncStatus(value: String?): LocalSyncStatus? =
        value?.let { LocalSyncStatus.valueOf(it) }
}

@Database(entities = [CallEventEntity::class], version = CallBridgeDatabase.VERSION, exportSchema = true)
@TypeConverters(LocalCallEnumsConverters::class)
abstract class CallBridgeDatabase : RoomDatabase() {

    abstract fun callEventDao(): CallEventDao

    companion object {
        const val VERSION = 1
        const val NAME = "callbridge.db"

        /**
         * Forward-only migration registry. Every schema change increments VERSION,
         * appends a Migration here, and its exported schema JSON (app/schemas) is committed.
         * Destructive fallback is permitted only for debug builds (see AppContainer).
         */
        val MIGRATIONS: Array<Migration> = arrayOf()
    }
}

package com.callbridge.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CallEventRepositoryTest {

    private lateinit var database: CallBridgeDatabase
    private lateinit var repository: CallEventRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, CallBridgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CallEventRepository(database.callEventDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun recordScreening_persistsPendingEvent() = runTest {
        val stored = repository.recordScreening(
            eventId = "evt-1",
            callerNumber = "+919876543210",
            callerName = "Rahul",
            eventTimestamp = 1000L,
        )

        assertTrue(stored)
        assertEquals(1, repository.count())
        val pending = repository.unsynchronizedEventsOnce()
        assertEquals(1, pending.size)
        assertEquals("evt-1", pending.first().eventId)
        assertEquals("+919876543210", pending.first().callerNumber)
        assertEquals(LocalSyncStatus.PENDING, pending.first().syncStatus)
        assertEquals(LocalEventType.SCREENING, pending.first().eventType)
    }

    @Test
    fun recordScreening_rejectsDuplicateEventId() = runTest {
        val first = repository.recordScreening(
            eventId = "evt-dup",
            callerNumber = "+919876543210",
            callerName = "Rahul",
            eventTimestamp = 1000L,
        )
        val duplicate = repository.recordScreening(
            eventId = "evt-dup",
            callerNumber = "+919876543210",
            callerName = "Rahul",
            eventTimestamp = 1000L,
            createdAt = 2000L,
        )

        assertTrue(first)
        assertFalse(duplicate)
        assertEquals(1, repository.count())
    }

    @Test
    fun markSynced_removesEventFromPendingQueue() = runTest {
        val stored = repository.recordScreening(
            eventId = "evt-2",
            callerNumber = "+919876543211",
            callerName = "Unknown",
            eventTimestamp = 2000L,
        )
        assertTrue("insert stored=$stored", stored)
        assertEquals(1, repository.count())
        val beforeOnce = repository.unsynchronizedEventsOnce()
        assertEquals("direct query", 1, beforeOnce.size)
        val flowBefore = repository.unsynchronizedEvents().first()
        assertEquals(1, flowBefore.size)

        assertTrue(repository.markSynced("evt-2"))

        val flowAfter = repository.unsynchronizedEvents().first()
        assertTrue(flowAfter.isEmpty())
        assertEquals(0, repository.pendingCount())
    }

    @Test
    fun markFailedAndRetryPending_transitions() = runTest {
        repository.recordScreening(
            eventId = "evt-3",
            callerNumber = null,
            callerName = "Unknown",
            eventTimestamp = 3000L,
        )

        assertTrue(repository.markFailed("evt-3"))
        assertEquals(0, repository.unsynchronizedEventsOnce().size)

        assertTrue(repository.retryPending("evt-3"))
        assertEquals(1, repository.unsynchronizedEventsOnce().size)
    }

    @Test
    fun markSynced_returnsFalseForUnknownEvent() = runTest {
        assertFalse(repository.markSynced("missing"))
    }

    @Test
    fun recentEvents_emitsNewestFirst() = runTest {
        repository.recordScreening(
            eventId = "evt-a",
            callerNumber = "+919876543210",
            callerName = "Rahul",
            eventTimestamp = 1000L,
        )
        repository.recordScreening(
            eventId = "evt-b",
            callerNumber = "+919876543211",
            callerName = "Unknown",
            eventTimestamp = 5000L,
        )
        repository.recordScreening(
            eventId = "evt-c",
            callerNumber = "+919812345678",
            callerName = "Meera",
            eventTimestamp = 9000L,
        )

        val recent = repository.recentEvents(limit = 2).first()

        assertEquals(listOf("evt-c", "evt-b"), recent.map { it.eventId })
    }
}

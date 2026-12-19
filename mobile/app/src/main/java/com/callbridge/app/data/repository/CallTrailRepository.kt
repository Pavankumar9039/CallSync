package com.callbridge.app.data.repository

import com.callbridge.app.data.model.CallEventRecord
import com.callbridge.app.data.model.CallStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

class CallTrailRepository {

    private val nextId = AtomicLong(0)

    private val _events = MutableStateFlow(seed())

    val events: StateFlow<List<CallEventRecord>> = _events.asStateFlow()

    fun byId(id: Long): CallEventRecord? = _events.value.firstOrNull { it.id == id }

    fun addScreeningEvent(
        callerNumber: String?,
        matchSource: String,
        callerName: String,
        detectedAt: Long,
        subscriptionLabel: String? = "SIM 1",
    ): CallEventRecord {
        val record = CallEventRecord(
            id = nextId.incrementAndGet(),
            callerNumber = callerNumber,
            callerName = callerName,
            matchSource = matchSource,
            status = CallStatus.Ringing,
            detectedAt = detectedAt,
            subscriptionLabel = subscriptionLabel,
        )
        _events.value = listOf(record) + _events.value
        return record
    }

    fun updateStatus(id: Long, status: CallStatus, answeredAt: Long? = null, endedAt: Long? = null) {
        _events.value = _events.value.map { existing ->
            if (existing.id == id) {
                val ended = endedAt ?: existing.endedAt
                existing.copy(
                    status = status,
                    answeredAt = answeredAt ?: existing.answeredAt,
                    endedAt = ended,
                    durationSec = if (answeredAt != null && ended != null) {
                        ((ended - answeredAt) / 1000).toInt()
                    } else {
                        null
                    },
                )
            } else {
                existing
            }
        }
    }

    private fun seed(): List<CallEventRecord> {
        val now = System.currentTimeMillis()
        val rows = listOf(
            CallEventRecord(
                id = nextId.incrementAndGet(),
                callerNumber = "+919876543210",
                callerName = "Rahul",
                matchSource = "contacts",
                status = CallStatus.Ended,
                detectedAt = now - 21 * 60_000,
                answeredAt = now - 20 * 60_000,
                endedAt = now - 15 * 60_000,
                durationSec = 300,
                subscriptionLabel = "SIM 1",
            ),
            CallEventRecord(
                id = nextId.incrementAndGet(),
                callerNumber = "+919876543211",
                callerName = "Unknown",
                matchSource = "unknown",
                status = CallStatus.Missed,
                detectedAt = now - 2 * 60 * 60_000,
                subscriptionLabel = "SIM 1",
            ),
            CallEventRecord(
                id = nextId.incrementAndGet(),
                callerNumber = "+919812345678",
                callerName = "Meera",
                matchSource = "contacts",
                status = CallStatus.Rejected,
                detectedAt = now - 5 * 60 * 60_000,
                subscriptionLabel = "SIM 2",
            ),
            CallEventRecord(
                id = nextId.incrementAndGet(),
                callerNumber = null,
                callerName = "Unknown",
                matchSource = "PERMISSION_DENIED",
                status = CallStatus.Withheld,
                detectedAt = now - 7 * 60 * 60_000,
                subscriptionLabel = "SIM 1",
            ),
        )
        return rows
    }
}

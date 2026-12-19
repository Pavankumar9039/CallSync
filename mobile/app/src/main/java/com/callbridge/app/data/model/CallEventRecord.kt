package com.callbridge.app.data.model

data class CallEventRecord(
    val id: Long,
    val callerNumber: String?,
    val callerName: String,
    val matchSource: String,
    val status: CallStatus,
    val detectedAt: Long,
    val answeredAt: Long? = null,
    val endedAt: Long? = null,
    val durationSec: Int? = null,
    val subscriptionLabel: String? = null,
) {
    val displayTitle: String
        get() = when {
            callerName.isNotBlank() && callerName != "Unknown" -> callerName
            callerNumber != null -> callerNumber
            else -> "Withheld number"
        }
}

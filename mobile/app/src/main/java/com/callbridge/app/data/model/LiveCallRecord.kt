package com.callbridge.app.data.model

data class LiveCallRecord(
    val callId: Long,
    val callerNumber: String?,
    val callerName: String,
    val startedAt: Long,
    val subtitle: String? = null,
)

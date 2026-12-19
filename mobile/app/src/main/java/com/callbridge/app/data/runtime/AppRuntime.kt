package com.callbridge.app.data.runtime

import com.callbridge.app.data.model.LiveCallRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AppRuntime {

    private val _liveCall = MutableStateFlow<LiveCallRecord?>(null)
    val liveCall: StateFlow<LiveCallRecord?> = _liveCall.asStateFlow()

    fun onIncoming(record: LiveCallRecord) {
        _liveCall.value = record
    }

    fun clear() {
        _liveCall.value = null
    }
}

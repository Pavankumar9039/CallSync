package com.callbridge.app.ui.callactivity

import androidx.lifecycle.ViewModel
import com.callbridge.app.AppContainer
import kotlinx.coroutines.flow.StateFlow
import com.callbridge.app.data.model.LiveCallRecord
import com.callbridge.app.data.runtime.AppRuntime

class CallActivityViewModel(container: AppContainer) : ViewModel() {

    val liveCall: StateFlow<LiveCallRecord?> = AppRuntime.liveCall
}

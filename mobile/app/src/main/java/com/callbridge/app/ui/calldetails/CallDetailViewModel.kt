package com.callbridge.app.ui.calldetails

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callbridge.app.AppContainer
import com.callbridge.app.data.model.CallEventRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CallDetailUiState(
    val loading: Boolean = true,
    val record: CallEventRecord? = null,
)

class CallDetailViewModel(private val container: AppContainer, private val callId: Long) : ViewModel() {

    private val _ui = MutableStateFlow(CallDetailUiState())
    val ui: StateFlow<CallDetailUiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            container.callTrail.events.collect { events ->
                val match = events.firstOrNull { it.id == callId }
                _ui.value = CallDetailUiState(loading = false, record = match)
            }
        }
    }
}

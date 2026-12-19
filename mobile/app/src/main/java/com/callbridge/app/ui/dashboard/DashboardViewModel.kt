package com.callbridge.app.ui.dashboard

import com.callbridge.app.AppContainer
import com.callbridge.app.data.model.CallEventRecord
import com.callbridge.app.data.model.DeviceRegistration
import com.callbridge.app.data.repository.PhoneGrants
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

data class DashboardUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val screeningRoleHeld: Boolean? = null,
    val backendOnline: Boolean? = null,
    val deviceRegistered: DeviceRegistration? = null,
    val lastSyncAt: Long? = null,
    val recentCalls: List<CallEventRecord> = emptyList(),
    val detectorEnabled: Boolean = true,
)

class DashboardViewModel(private val container: AppContainer) : ViewModel() {

    private val _ui = MutableStateFlow(DashboardUiState())
    val ui = _ui.asStateFlow()

    init {
        container.callTrail.events
            .onEach { events -> _ui.update { it.copy(recentCalls = events.take(8)) } }
            .launchIn(viewModelScope)
        container.pairing.device
            .onEach { device -> _ui.update { it.copy(deviceRegistered = device) } }
            .launchIn(viewModelScope)
        container.settings.values
            .onEach { settings -> _ui.update { it.copy(detectorEnabled = settings.detectorEnabled) } }
            .launchIn(viewModelScope)
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, error = null) }
            delay(700)
            _ui.update { current ->
                current.copy(
                    loading = false,
                    screeningRoleHeld = PhoneGrants.screeningRoleHeld(container.context),
                    backendOnline = true,
                    lastSyncAt = System.currentTimeMillis(),
                )
            }
        }
    }

    fun signOut(onDone: () -> Unit) {
        viewModelScope.launch {
            container.session.signOut()
            onDone()
        }
    }
}

private inline fun MutableStateFlow<DashboardUiState>.update(transform: (DashboardUiState) -> DashboardUiState) {
    value = transform(value)
}

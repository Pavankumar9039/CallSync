package com.callbridge.app.ui.devicepairing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callbridge.app.AppContainer
import com.callbridge.app.data.model.DeviceRegistrationState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PairingUiState(
    val deviceName: String = "",
    val pairingCode: String = "CB-4F7K-99A2",
    val submitting: Boolean = false,
    val registeredState: DeviceRegistrationState? = null,
    val registeredDeviceName: String? = null,
    val error: String? = null,
    val result: String? = null,
)

class PairingViewModel(private val container: AppContainer) : ViewModel() {

    private val _ui = MutableStateFlow(
        PairingUiState(
            registeredState = container.pairing.device.value?.state,
            registeredDeviceName = container.pairing.device.value?.deviceName,
        ),
    )
    val ui = _ui.asStateFlow()

    fun onDeviceNameChange(value: String) = mutate { it.copy(deviceName = value, error = null) }

    fun pair() {
        val current = _ui.value
        if (current.submitting) return
        val code = current.pairingCode.replace("-", "")
        if (code.length < 8) {
            mutate { it.copy(error = "Pairing code must be at least 8 characters (excluding dashes).") }
            return
        }
        viewModelScope.launch {
            mutate {
                it.copy(
                    submitting = true,
                    error = null,
                    registeredState = DeviceRegistrationState.Pending,
                    registeredDeviceName = current.deviceName.ifBlank { "CallBridge phone" },
                )
            }
            container.pairing.setPending(current.deviceName)
            delay(900)
            val registration = container.pairing.complete(current.deviceName)
            mutate {
                it.copy(
                    submitting = false,
                    registeredState = registration.state,
                    registeredDeviceName = registration.deviceName,
                    result = "Device paired at ${registration.deviceName} (${code}).",
                )
            }
        }
    }

    fun revoke() {
        container.pairing.revoke()
        mutate {
            it.copy(
                registeredState = null,
                registeredDeviceName = null,
                result = "Device registration revoked. Re-pair to keep receiving events.",
            )
        }
    }

    private fun mutate(transform: (PairingUiState) -> PairingUiState) {
        _ui.value = transform(_ui.value)
    }
}

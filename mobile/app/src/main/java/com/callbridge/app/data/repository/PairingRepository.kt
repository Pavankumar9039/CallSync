package com.callbridge.app.data.repository

import android.os.Build
import com.callbridge.app.data.model.DeviceRegistration
import com.callbridge.app.data.model.DeviceRegistrationState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PairingRepository {

    private val _device: MutableStateFlow<DeviceRegistration?> = MutableStateFlow(
        DeviceRegistration(
            deviceName = "${Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }} ${Build.MODEL.orEmpty()}",
            model = Build.MODEL.orEmpty(),
            state = DeviceRegistrationState.Registered,
            registeredAt = System.currentTimeMillis() - 3 * 24 * 60 * 60_000,
        ),
    )

    val device: StateFlow<DeviceRegistration?> = _device.asStateFlow()

    fun setPending(deviceName: String) {
        _device.value = DeviceRegistration(
            deviceName = deviceName.ifBlank { "CallBridge phone" },
            model = Build.MODEL.orEmpty(),
            state = DeviceRegistrationState.Pending,
            registeredAt = 0,
        )
    }

    fun complete(deviceName: String): DeviceRegistration {
        val registration = DeviceRegistration(
            deviceName = deviceName.ifBlank { "CallBridge phone" },
            model = Build.MODEL.orEmpty(),
            state = DeviceRegistrationState.Registered,
            registeredAt = System.currentTimeMillis(),
        )
        _device.value = registration
        return registration
    }

    fun revoke() {
        _device.value = null
    }
}

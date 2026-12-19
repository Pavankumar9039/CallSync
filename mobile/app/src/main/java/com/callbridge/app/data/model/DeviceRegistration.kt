package com.callbridge.app.data.model

enum class DeviceRegistrationState { Registered, Pending, Failed }

data class DeviceRegistration(
    val deviceName: String,
    val model: String,
    val state: DeviceRegistrationState,
    val registeredAt: Long,
)

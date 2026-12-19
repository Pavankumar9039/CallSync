package com.callbridge.app.data.model

data class LoginSession(
    val email: String,
    val displayName: String,
)

data class DeviceSettingState(
    val detectorEnabled: Boolean,
    val contactsMatchingEnabled: Boolean,
    val autoUploadEvents: Boolean,
    val apiBaseUrl: String,
)

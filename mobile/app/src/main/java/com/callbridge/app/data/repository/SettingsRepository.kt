package com.callbridge.app.data.repository

import android.content.Context
import com.callbridge.app.BuildConfig
import com.callbridge.app.data.model.DeviceSettingState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository {

    private val _values = MutableStateFlow(
        DeviceSettingState(
            detectorEnabled = true,
            contactsMatchingEnabled = true,
            autoUploadEvents = true,
            apiBaseUrl = BuildConfig.API_BASE_URL,
        ),
    )

    val values: StateFlow<DeviceSettingState> = _values.asStateFlow()

    fun update(transform: (DeviceSettingState) -> DeviceSettingState) {
        _values.value = transform(_values.value)
    }
}

object PhoneGrants {

    fun screeningRoleHeld(context: Context): Boolean {
        val roleManager = context.getSystemService(android.app.role.RoleManager::class.java)
        return roleManager?.isRoleHeld(android.app.role.RoleManager.ROLE_CALL_SCREENING) == true
    }

    fun phoneStateGranted(context: Context): Boolean =
        context.checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED

    fun contactsGranted(context: Context): Boolean =
        context.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
}

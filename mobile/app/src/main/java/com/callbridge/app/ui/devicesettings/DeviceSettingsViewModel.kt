package com.callbridge.app.ui.devicesettings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callbridge.app.AppContainer
import com.callbridge.app.data.model.DeviceSettingState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsUiState(
    val values: DeviceSettingState,
    val apiBaseUrlInput: String,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null,
)

class DeviceSettingsViewModel(private val container: AppContainer) : ViewModel() {

    private val _ui = MutableStateFlow(SettingsUiState(values = container.settings.values.value, apiBaseUrlInput = container.settings.values.value.apiBaseUrl))
    val ui: StateFlow<SettingsUiState> = _ui.asStateFlow()

    fun onApiBaseUrlChange(value: String) =
        mutate { it.copy(apiBaseUrlInput = value, error = null, saved = false) }

    fun setDetectorEnabled(enabled: Boolean) =
        updateSettings { it.copy(detectorEnabled = enabled) }

    fun setContactsMatching(enabled: Boolean) =
        updateSettings { it.copy(contactsMatchingEnabled = enabled) }

    fun setAutoUpload(enabled: Boolean) =
        updateSettings { it.copy(autoUploadEvents = enabled) }

    fun save() {
        val input = _ui.value.apiBaseUrlInput.trim()
        if (!input.startsWith("http://") && !input.startsWith("https://")) {
            mutate { it.copy(error = "Base URL must start with http:// or https://") }
            return
        }
        viewModelScope.launch {
            mutate { it.copy(saving = true) }
            delay(300)
            updateSettings { it.copy(apiBaseUrl = input) }
            mutate { it.copy(saving = false, saved = true, error = null) }
        }
    }

    private fun updateSettings(transform: (DeviceSettingState) -> DeviceSettingState) {
        container.settings.update(transform)
        _ui.value = _ui.value.copy(values = container.settings.values.value, saved = false, error = null)
    }

    private fun mutate(transform: (SettingsUiState) -> SettingsUiState) {
        _ui.value = transform(_ui.value)
    }
}

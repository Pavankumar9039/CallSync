package com.callbridge.app.ui.devicesettings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.callbridge.app.AppContainer
import com.callbridge.app.ui.components.PrimaryButton
import com.callbridge.app.ui.components.ScreenDivision
import com.callbridge.app.ui.components.ScreenScaffold
import com.callbridge.app.ui.components.StatusCard
import com.callbridge.app.ui.components.StatusLevel

@Composable
fun DeviceSettingsRoute(container: AppContainer, onBack: () -> Unit) {
    val factory = viewModelFactory {
        initializer { DeviceSettingsViewModel(container) }
    }
    val viewModel: DeviceSettingsViewModel = viewModel(factory = factory)
    val state by viewModel.ui.collectAsStateWithLifecycle()

    DeviceSettingsScreen(
        state = state,
        onApiBaseUrlChange = viewModel::onApiBaseUrlChange,
        onDetectorToggle = viewModel::setDetectorEnabled,
        onContactsToggle = viewModel::setContactsMatching,
        onAutoUploadToggle = viewModel::setAutoUpload,
        onSave = viewModel::save,
        onBack = onBack,
    )
}

@Composable
private fun SettingsSwitch(
    title: String,
    supporting: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            androidx.compose.material3.Text(title, style = MaterialTheme.typography.bodyLarge)
            androidx.compose.material3.Text(
                supporting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}


@Composable
private fun DeviceSettingsScreen(
    state: SettingsUiState,
    onApiBaseUrlChange: (String) -> Unit,
    onDetectorToggle: (Boolean) -> Unit,
    onContactsToggle: (Boolean) -> Unit,
    onAutoUploadToggle: (Boolean) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenScaffold(title = "Device settings") {
        StatusCard(
            title = "Call detection",
            value = if (state.values.detectorEnabled) "Enabled" else "Disabled",
            level = if (state.values.detectorEnabled) StatusLevel.Good else StatusLevel.Warning,
            supporting = "Screens incoming calls via CallScreeningService",
        )
        Spacer(Modifier.height(12.dp))

        SettingsSwitch(
            title = "Run call screening detector",
            supporting = "Off: incoming calls are not screened (call log stays untouched)",
            checked = state.values.detectorEnabled,
            onToggle = onDetectorToggle,
        )
        SettingsSwitch(
            title = "On-device contact matching",
            supporting = "Resolves caller names on the phone; the backend receives the number only",
            checked = state.values.contactsMatchingEnabled,
            onToggle = onContactsToggle,
        )
        SettingsSwitch(
            title = "Upload call events to backend",
            supporting = "Queues events and synchronizes with the laptop client",
            checked = state.values.autoUploadEvents,
            onToggle = onAutoUploadToggle,
        )

        ScreenDivision()

        OutlinedTextField(
            value = state.apiBaseUrlInput,
            onValueChange = onApiBaseUrlChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Backend base URL") },
        )

        if (state.error != null) {
            Text(
                state.error ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Spacer(Modifier.height(16.dp))
        PrimaryButton(label = "Save", onClick = onSave, enabled = !state.saving, modifier = Modifier.fillMaxWidth())
        if (state.saving) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        if (state.saved) {
            Text(
                "Settings saved",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

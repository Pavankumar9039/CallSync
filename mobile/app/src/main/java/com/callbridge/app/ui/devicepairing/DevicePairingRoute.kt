package com.callbridge.app.ui.devicepairing

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.callbridge.app.ui.components.SectionHeader
import com.callbridge.app.ui.components.StatusCard
import com.callbridge.app.ui.components.StatusLevel

@Composable
fun DevicePairingRoute(container: AppContainer, onDone: () -> Unit, onBack: () -> Unit) {
    val factory = viewModelFactory {
        initializer { PairingViewModel(container) }
    }
    val viewModel: PairingViewModel = viewModel(factory = factory)
    val state by viewModel.ui.collectAsStateWithLifecycle()

    DevicePairingScreen(
        state = state,
        onDeviceNameChange = viewModel::onDeviceNameChange,
        onPair = viewModel::pair,
        onRevoke = viewModel::revoke,
        onDone = onDone,
    )
}

@Composable
private fun DevicePairingScreen(
    state: PairingUiState,
    onDeviceNameChange: (String) -> Unit,
    onPair: () -> Unit,
    onRevoke: () -> Unit,
    onDone: () -> Unit,
) {
    ScreenScaffold(title = "Device pairing") {
        Text(
            "This phone receives a one-time pairing code from the laptop client during production onboarding (QR flow, SRS §14). The scaffold shows the manual code path.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))

        StatusCard(
            title = "Current device",
            value = state.registeredDeviceName ?: "No device",
            level = when (state.registeredState) {
                com.callbridge.app.data.model.DeviceRegistrationState.Registered -> StatusLevel.Good
                com.callbridge.app.data.model.DeviceRegistrationState.Pending -> StatusLevel.Warning
                null, com.callbridge.app.data.model.DeviceRegistrationState.Failed -> StatusLevel.Error
            },
            supporting = "Model registered from device fingerprint",
        )

        ScreenDivision()

        SectionHeader("Pairing code")
        Text(state.pairingCode, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
        SectionHeader("Device name")
        OutlinedTextField(
            value = state.deviceName,
            onValueChange = onDeviceNameChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Pixel 7 · Personal") },
        )

        if (state.error != null) {
            Spacer(Modifier.height(12.dp))
            androidx.compose.material3.Text(
                state.error ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            label = if (state.submitting) "Pairing…" else "Pair device",
            onClick = onPair,
            enabled = !state.submitting,
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.submitting) {
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        if (state.result != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                state.result ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        ScreenDivision()
        TextButton(onClick = onRevoke) { Text("Revoke registration on this phone") }
        TextButton(onClick = onDone) { Text("Done") }
    }
}

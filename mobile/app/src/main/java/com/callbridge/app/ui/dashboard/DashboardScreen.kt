package com.callbridge.app.ui.dashboard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.callbridge.app.data.model.DeviceRegistrationState
import com.callbridge.app.ui.components.CallEventRow
import com.callbridge.app.ui.components.EmptyState
import com.callbridge.app.ui.components.ErrorBanner
import com.callbridge.app.ui.components.ScreenDivision
import com.callbridge.app.ui.components.ScreenScaffold
import com.callbridge.app.ui.components.SectionHeader
import com.callbridge.app.ui.components.StatusCard
import com.callbridge.app.ui.components.StatusLevel
import com.callbridge.app.ui.components.TimeFormat

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onRefresh: () -> Unit,
    onOpenCallDetail: (Long) -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenCallActivity: () -> Unit,
    onOpenPairing: () -> Unit,
    onOpenSettings: () -> Unit,
    onAbout: () -> Unit,
    onSignOut: () -> Unit,
) {
    ScreenScaffold(
        title = "CallBridge",
        action = {
            TextButton(onClick = onRefresh) { Text("Refresh") }
            TextButton(onClick = onAbout) { Text("About") }
        },
    ) {
        Text(
            "Signed in · personal phone protection during working hours",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))

        if (state.loading) {
            androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
        }

        if (state.error != null) {
            ErrorBanner(message = state.error, onRetry = onRefresh)
        }

        SectionHeader("System status")
        StatusCard(
            title = "Call screening status",
            value = when {
                !state.detectorEnabled -> "Detector disabled (settings)"
                state.screeningRoleHeld == true -> "Active"
                state.screeningRoleHeld == null -> "Checking…"
                else -> "Not active — role missing"
            },
            level = when {
                !state.detectorEnabled -> StatusLevel.Warning
                state.screeningRoleHeld == true -> StatusLevel.Good
                state.screeningRoleHeld == null -> StatusLevel.Neutral
                else -> StatusLevel.Error
            },
            supporting = when {
                state.screeningRoleHeld == true -> "ROLE_CALL_SCREENING held by CallBridge"
                else -> "Open permission setup to grant the screening role"
            },
        )
        Spacer(Modifier.height(8.dp))
        StatusCard(
            title = "Backend connection",
            value = if (state.backendOnline == false) "Offline" else "Online",
            level = if (state.backendOnline == false) StatusLevel.Error else StatusLevel.Good,
            supporting = "Upload target: backend/CallBridge.Api (dev build)",
        )
        Spacer(Modifier.height(8.dp))
        StatusCard(
            title = "Device registration",
            value = when (state.deviceRegistered?.state) {
                DeviceRegistrationState.Registered -> "Registered"
                DeviceRegistrationState.Pending -> "Pending pairing"
                DeviceRegistrationState.Failed -> "Failed"
                null -> "No device"
            },
            level = when (state.deviceRegistered?.state) {
                DeviceRegistrationState.Registered -> StatusLevel.Good
                DeviceRegistrationState.Pending -> StatusLevel.Warning
                else -> StatusLevel.Error
            },
            supporting = state.deviceRegistered?.let { it.deviceName },
        )
        Spacer(Modifier.height(8.dp))
        StatusCard(
            title = "Last synchronization",
            value = state.lastSyncAt?.let { TimeFormat.relative(it) } ?: "Never",
            level = StatusLevel.Neutral,
            supporting = state.lastSyncAt?.let { TimeFormat.clock(it) },
        )

        ScreenDivision()

        SectionHeader("Recent call events")
        if (state.recentCalls.isEmpty()) {
            EmptyState(
                title = "No calls yet",
                supporting = "Incoming call events appear here once the screening detector fires.",
            )
        } else {
            Column {
                state.recentCalls.forEachIndexed { index, record ->
                    CallEventRow(
                        record = record,
                        onClick = { onOpenCallDetail(record.id) },
                    )
                    if (index != state.recentCalls.lastIndex) {
                        androidx.compose.material3.HorizontalDivider()
                    }
                }
            }
        }

        ScreenDivision()

        SectionHeader("Actions")
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onOpenPermissions) { Text("Permissions") }
            Spacer(Modifier.width(4.dp))
            TextButton(onClick = onOpenCallActivity) { Text("Live call") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onOpenPairing) { Text("Device pairing") }
            Spacer(Modifier.width(4.dp))
            TextButton(onClick = onOpenSettings) { Text("Device settings") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onSignOut) { Text("Sign out") }
        }
    }
}

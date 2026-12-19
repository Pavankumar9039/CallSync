package com.callbridge.app.ui.permissions

import android.Manifest
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.callbridge.app.AppContainer
import com.callbridge.app.ui.components.PrimaryButton
import com.callbridge.app.ui.components.ScreenScaffold
import com.callbridge.app.ui.components.StatusCard
import com.callbridge.app.ui.components.StatusLevel

@Composable
fun PermissionsRoute(container: AppContainer, onDone: () -> Unit, onAbout: () -> Unit) {
    val factory = viewModelFactory {
        initializer { PermissionsViewModel(container) }
    }
    val viewModel: PermissionsViewModel = viewModel(factory = factory)
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context as? Activity }

    LaunchedEffect(Unit) { viewModel.refresh() }

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        viewModel.setOutcome(
            if (result.resultCode == Activity.RESULT_OK) {
                "Call screening role granted."
            } else {
                "Call screening role denied."
            },
        )
    }

    val phoneStateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.setOutcome(
            if (granted) {
                "READ_PHONE_STATE granted."
            } else {
                "READ_PHONE_STATE denied — screening continues with Telecom data only."
            },
        )
    }

    val contactsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.setOutcome(
            if (granted) {
                "READ_CONTACTS granted — caller names stay on-device."
            } else {
                "READ_CONTACTS denied — callers will show as Unknown."
            },
        )
    }

    PermissionsScreen(
        state = state,
        onRequestRole = {
            val intent = activity?.let { viewModel.roleRequestIntent(it) }
            if (intent != null) roleLauncher.launch(intent)
        },
        onRequestPhoneState = { phoneStateLauncher.launch(Manifest.permission.READ_PHONE_STATE) },
        onRequestContacts = { contactsLauncher.launch(Manifest.permission.READ_CONTACTS) },
        onAbout = onAbout,
        onDone = onDone,
    )
}

@Composable
private fun PermissionsScreen(
    state: PermissionsUiState,
    onRequestRole: () -> Unit,
    onRequestPhoneState: () -> Unit,
    onRequestContacts: () -> Unit,
    onAbout: () -> Unit,
    onDone: () -> Unit,
) {
    ScreenScaffold(title = "Permissions setup", action = {
        TextButton(onClick = onAbout) { Text("About") }
    }) {
        Text(
            "CallBridge never reads call audio and never uploads your contact list. Grants below decide only how much detail each screening event can include.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))

        StatusCard(
            title = "ROLE_CALL_SCREENING",
            value = grantLabel(state.screeningRoleHeld),
            level = grantLevel(state.screeningRoleHeld),
            supporting = "System binds CallScreenService for every incoming call (mandatory).",
        )
        Spacer(Modifier.height(4.dp))
        PrimaryButton(
            label = "Request screening role",
            onClick = onRequestRole,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(12.dp))
        StatusCard(
            title = "READ_PHONE_STATE",
            value = grantLabel(state.phoneStateGranted),
            level = grantLevel(state.phoneStateGranted),
            supporting = "Optional — telephony state detector (answered/missed classification groundwork).",
        )
        Spacer(Modifier.height(4.dp))
        PrimaryButton(
            label = "Request phone state",
            onClick = onRequestPhoneState,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(12.dp))
        StatusCard(
            title = "READ_CONTACTS",
            value = grantLabel(state.contactsGranted),
            level = grantLevel(state.contactsGranted),
            supporting = "Optional — on-device caller name lookup; number alone is enough to work.",
        )
        Spacer(Modifier.height(4.dp))
        PrimaryButton(
            label = "Request contacts",
            onClick = onRequestContacts,
            modifier = Modifier.fillMaxWidth(),
        )

        if (state.outcome != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                state.outcome ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Spacer(Modifier.height(20.dp))
        PrimaryButton(label = "Done", onClick = onDone, modifier = Modifier.fillMaxWidth())
    }
}

private fun grantLabel(granted: Boolean?): String = when (granted) {
    true -> "Granted"
    false -> "Not granted"
    null -> "Checking…"
}

private fun grantLevel(granted: Boolean?): StatusLevel = when (granted) {
    true -> StatusLevel.Good
    false -> StatusLevel.Error
    null -> StatusLevel.Neutral
}

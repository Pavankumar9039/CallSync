package com.callbridge.app.ui.login

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.callbridge.app.AppContainer
import com.callbridge.app.ui.components.ErrorBanner
import com.callbridge.app.ui.components.PrimaryButton
import com.callbridge.app.ui.components.ScreenScaffold
import com.callbridge.app.ui.components.SectionHeader

@Composable
fun LoginRoute(container: AppContainer, onSignedIn: () -> Unit, onAbout: () -> Unit) {
    val factory = viewModelFactory {
        initializer { LoginViewModel(container) }
    }
    val viewModel: LoginViewModel = viewModel(factory = factory)
    val state by viewModel.ui.collectAsStateWithLifecycle()

    if (state.signedIn) {
        onSignedIn()
    }

    LoginScreen(
        state = state,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSubmit = viewModel::submit,
        onAbout = onAbout,
    )
}

@Composable
private fun LoginScreen(
    state: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onAbout: () -> Unit,
) {
    ScreenScaffold(title = "Sign in", action = {
        androidx.compose.material3.TextButton(onClick = onAbout) { Text("About") }
    }) {
        Text(
            "Know who is calling while your phone rests in the locker.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        SectionHeader("Employee email")
        OutlinedTextField(
            value = state.email,
            onValueChange = onEmailChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("employee@company.com") },
        )
        Spacer(Modifier.height(12.dp))
        SectionHeader("Password")
        OutlinedTextField(
            value = state.password,
            onValueChange = onPasswordChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("••••••") },
        )

        if (state.error != null) {
            Spacer(Modifier.height(12.dp))
            ErrorBanner(message = state.error)
        }

        Spacer(Modifier.height(20.dp))
        PrimaryButton(label = "Continue", onClick = onSubmit, enabled = !state.loading, modifier = Modifier.fillMaxWidth())
        if (state.loading) {
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "Scaffold build: authentication is simulated — any email and a 6+ character password are accepted. Real JWT wiring lands with the backend integration phase (SRS §13).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

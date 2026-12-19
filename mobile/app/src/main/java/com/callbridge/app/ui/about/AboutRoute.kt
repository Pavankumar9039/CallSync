package com.callbridge.app.ui.about

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.callbridge.app.AppContainer
import com.callbridge.app.BuildConfig
import com.callbridge.app.ui.components.ScreenDivision
import com.callbridge.app.ui.components.ScreenScaffold
import com.callbridge.app.ui.components.SectionHeader

@Composable
fun AboutRoute(container: AppContainer, onBack: () -> Unit) {
    ScreenScaffold(title = "About") {
        Text("CallBridge", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Caller awareness for office-laptop employees. Detects incoming calls on your personal phone during locker hours and mirrors the event to your work laptop.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ScreenDivision()
        AboutRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        AboutRow("Screening service", "CallScreeningService via ROLE_CALL_SCREENING")
        AboutRow("Contact matching", "On-device only · nothing leaves the phone")
        AboutRow("Call audio", "Never accessed")
        ScreenDivision()
        SectionHeader("Related documents")
        Text(
            "Documentation/Requirements.md (SRS v1.0.0) · Documentation/adr/0001-monorepo.md",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.bodyLarge)
}

package com.callbridge.app.ui.calldetails

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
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
import com.callbridge.app.data.model.CallStatus
import com.callbridge.app.ui.components.CallStatusStyle
import com.callbridge.app.ui.components.EmptyState
import com.callbridge.app.ui.components.LoadingBox
import com.callbridge.app.ui.components.ScreenDivision
import com.callbridge.app.ui.components.ScreenScaffold
import com.callbridge.app.ui.components.SectionHeader
import com.callbridge.app.ui.components.TimeFormat

@Composable
fun CallDetailRoute(container: AppContainer, callId: Long, onBack: () -> Unit) {
    val factory = viewModelFactory {
        initializer { CallDetailViewModel(container, callId) }
    }
    val viewModel: CallDetailViewModel = viewModel(factory = factory)
    val state by viewModel.ui.collectAsStateWithLifecycle()

    CallDetailScreen(state = state, onBack = onBack)
}

@Composable
private fun CallDetailScreen(state: CallDetailUiState, onBack: () -> Unit) {
    ScreenScaffold(title = "Call details") {
        when {
            state.loading -> LoadingBox()
            state.record == null -> {
                EmptyState(title = "Call not found", supporting = "The record id is unknown or the event was purged.")
                com.callbridge.app.ui.components.PrimaryButton(label = "Back", onClick = onBack, modifier = Modifier.fillMaxWidth())
            }
            else -> {
                val record = state.record ?: return@ScreenScaffold
                SectionHeader("Caller")
                CallSummaryRow(label = "Name", value = record.callerName)
                CallSummaryRow(label = "Number", value = record.callerNumber ?: "Withheld")
                CallSummaryRow(label = "SIM", value = record.subscriptionLabel ?: "Default")
                CallSummaryRow(label = "Name source", value = record.matchSource)

                ScreenDivision()

                SectionHeader("Outcome")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = CallStatusStyle.label(record.status),
                        style = MaterialTheme.typography.titleMedium,
                        color = CallStatusStyle.color(record.status),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = record.durationSec?.let { "duration ${TimeFormat.duration(it)}" } ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                ScreenDivision()

                SectionHeader("Timeline")
                TimelineRow("Detected", TimeFormat.clock(record.detectedAt))
                record.answeredAt?.let { TimelineRow("Answered", TimeFormat.clock(it)) }
                record.endedAt?.let { TimelineRow("Ended", TimeFormat.clock(it)) }
                if (record.status == CallStatus.Ringing) {
                    TimelineRow("Ringing", "in progress")
                    TimelineRow("Outcome", "reported by status pipeline once the call settles")
                }
            }
        }
    }
}

@Composable
private fun CallSummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(104.dp),
        )
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun TimelineRow(step: String, time: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            step,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(120.dp),
        )
        Text(time, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

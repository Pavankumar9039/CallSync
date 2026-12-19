package com.callbridge.app.ui.callactivity

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.callbridge.app.AppContainer
import com.callbridge.app.data.model.LiveCallRecord
import com.callbridge.app.ui.components.PrimaryButton
import com.callbridge.app.ui.components.ScreenScaffold
import com.callbridge.app.ui.components.SectionHeader
import com.callbridge.app.ui.components.StatusCard
import com.callbridge.app.ui.components.StatusLevel
import com.callbridge.app.ui.components.TimeFormat
import kotlinx.coroutines.delay

@Composable
fun CallActivityRoute(
    container: AppContainer,
    onOpenCallDetail: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val factory = viewModelFactory {
        initializer { CallActivityViewModel(container) }
    }
    val viewModel: CallActivityViewModel = viewModel(factory = factory)
    val live by viewModel.liveCall.collectAsStateWithLifecycle()

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(live?.callId) {
        while (live != null) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }

    CallActivityScreen(
        live = live,
        now = now,
        onOpenCallDetail = onOpenCallDetail,
        onBack = onBack,
    )
}

@Composable
private fun CallActivityScreen(
    live: LiveCallRecord?,
    now: Long,
    onOpenCallDetail: (Long) -> Unit,
    onBack: () -> Unit,
) {
    ScreenScaffold(title = "Call activity") {
        if (live == null) {
            com.callbridge.app.ui.components.EmptyState(
                title = "No active call",
                supporting = "When the screening detector fires, the live session appears here.",
            )
            PrimaryButton(label = "Back", onClick = onBack, modifier = Modifier.fillMaxWidth())
        } else {
            SectionHeader("Incoming call")
            StatusCard(
                title = "Elapsed",
                value = TimeFormat.duration(((now - live.startedAt) / 1000).toInt()) + " ongoing",
                level = StatusLevel.Warning,
                supporting = "Detected at ${TimeFormat.clock(live.startedAt)}",
            )
            Spacer(Modifier.height(8.dp))
            StatusCard(
                title = "Caller",
                value = live.callerName,
                level = StatusLevel.Neutral,
                supporting = live.callerNumber ?: "Withheld number",
            )
            Spacer(Modifier.height(8.dp))
            StatusCard(
                title = "Outcome",
                value = "Pending — detector reports the finished state after the call",
                level = StatusLevel.Neutral,
                supporting = "Answered/missed classification arrives via the status pipeline (SRS §16).",
            )
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = { onOpenCallDetail(live.callId) }) {
                Text("Open call details")
            }
            Spacer(Modifier.height(8.dp))
            PrimaryButton(label = "Back", onClick = onBack, modifier = Modifier.fillMaxWidth())
        }
    }
}

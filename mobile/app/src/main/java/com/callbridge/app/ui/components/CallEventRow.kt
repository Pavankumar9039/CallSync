package com.callbridge.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.callbridge.app.data.model.CallEventRecord
import com.callbridge.app.ui.theme.StatusError
import com.callbridge.app.ui.theme.StatusGood
import com.callbridge.app.ui.theme.StatusNeutral
import com.callbridge.app.ui.theme.StatusWarning
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object CallStatusStyle {

    private val formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

    fun label(status: com.callbridge.app.data.model.CallStatus): String =
        when (status) {
            com.callbridge.app.data.model.CallStatus.Ringing -> "Ringing"
            com.callbridge.app.data.model.CallStatus.Answered -> "Answered"
            com.callbridge.app.data.model.CallStatus.NotAnswered -> "Not answered"
            com.callbridge.app.data.model.CallStatus.Missed -> "Missed"
            com.callbridge.app.data.model.CallStatus.Rejected -> "Rejected"
            com.callbridge.app.data.model.CallStatus.Ended -> "Ended"
            com.callbridge.app.data.model.CallStatus.Cancelled -> "Cancelled"
            com.callbridge.app.data.model.CallStatus.Withheld -> "Withheld"
        }

    fun color(status: com.callbridge.app.data.model.CallStatus) = when (status) {
        com.callbridge.app.data.model.CallStatus.Answered, com.callbridge.app.data.model.CallStatus.Ended -> StatusGood
        com.callbridge.app.data.model.CallStatus.Missed, com.callbridge.app.data.model.CallStatus.Cancelled -> StatusError
        com.callbridge.app.data.model.CallStatus.Rejected, com.callbridge.app.data.model.CallStatus.Ringing -> StatusWarning
        com.callbridge.app.data.model.CallStatus.NotAnswered, com.callbridge.app.data.model.CallStatus.Withheld -> StatusNeutral
    }

    fun clockOf(millis: Long): String =
        formatter.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
}

@Composable
fun CallEventRow(
    record: CallEventRecord,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(CallStatusStyle.color(record.status), CircleShape),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = record.displayTitle, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = record.callerNumber ?: "Withheld number",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = CallStatusStyle.label(record.status),
                style = MaterialTheme.typography.labelMedium,
                color = CallStatusStyle.color(record.status),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = CallStatusStyle.clockOf(record.detectedAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

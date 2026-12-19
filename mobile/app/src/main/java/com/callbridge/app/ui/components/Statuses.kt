package com.callbridge.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.callbridge.app.ui.theme.StatusError
import com.callbridge.app.ui.theme.StatusGood
import com.callbridge.app.ui.theme.StatusNeutral
import com.callbridge.app.ui.theme.StatusWarning

enum class StatusLevel { Good, Warning, Error, Neutral }

val StatusLevel.color: Color
    get() = when (this) {
        StatusLevel.Good -> StatusGood
        StatusLevel.Warning -> StatusWarning
        StatusLevel.Error -> StatusError
        StatusLevel.Neutral -> StatusNeutral
    }

@Composable
fun StatusCard(
    title: String,
    value: String,
    level: StatusLevel,
    supporting: String? = null,
    modifier: Modifier = Modifier,
) {
    CardHost(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .size(14.dp)
                    .background(level.color, CircleShape),
            )
            Column(modifier = Modifier.padding(end = 16.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = value, style = MaterialTheme.typography.bodyLarge)
                if (supporting != null) {
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CardHost(modifier: Modifier, content: @Composable () -> Unit) {
    androidx.compose.material3.Card(modifier = modifier.fillMaxWidth()) {
        content()
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    )
}

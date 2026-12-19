package com.callbridge.app.ui.splash

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.callbridge.app.AppContainer
import com.callbridge.app.ui.navigation.Routes
import kotlinx.coroutines.delay

@Composable
fun SplashRoute(container: AppContainer, onDecide: (String) -> Unit) {
    LaunchedEffect(container) {
        delay(700)
        val signedIn = container.session.session.value != null
        onDecide(if (signedIn) Routes.DASHBOARD else Routes.LOGIN)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("CallBridge", style = MaterialTheme.typography.displaySmall)
            Text(
                "Caller awareness for the office laptop",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            LinearProgressIndicator(modifier = Modifier.padding(horizontal = 64.dp))
        }
    }
}

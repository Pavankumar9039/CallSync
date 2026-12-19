package com.callbridge.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.callbridge.app.ui.navigation.AppNavHost
import com.callbridge.app.ui.theme.CallBridgeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as CallBridgeApplication).container
        setContent {
            CallBridgeTheme {
                AppNavHost(container = container)
            }
        }
    }
}

package com.callbridge.app.ui.dashboard

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.callbridge.app.AppContainer

@Composable
fun DashboardRoute(
    container: AppContainer,
    onOpenCallDetail: (Long) -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenCallActivity: () -> Unit,
    onOpenPairing: () -> Unit,
    onOpenSettings: () -> Unit,
    onAbout: () -> Unit,
    onSignOut: () -> Unit,
) {
    val factory = viewModelFactory {
        initializer { DashboardViewModel(container) }
    }
    val viewModel: DashboardViewModel = viewModel(factory = factory)
    val state by viewModel.ui.collectAsStateWithLifecycle()

    DashboardScreen(
        state = state,
        onRefresh = viewModel::refresh,
        onOpenCallDetail = onOpenCallDetail,
        onOpenPermissions = onOpenPermissions,
        onOpenCallActivity = onOpenCallActivity,
        onOpenPairing = onOpenPairing,
        onOpenSettings = onOpenSettings,
        onAbout = onAbout,
        onSignOut = { viewModel.signOut(onSignOut) },
    )
}

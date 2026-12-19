package com.callbridge.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.callbridge.app.AppContainer
import com.callbridge.app.ui.about.AboutRoute
import com.callbridge.app.ui.callactivity.CallActivityRoute
import com.callbridge.app.ui.calldetails.CallDetailRoute
import com.callbridge.app.ui.dashboard.DashboardRoute
import com.callbridge.app.ui.devicepairing.DevicePairingRoute
import com.callbridge.app.ui.devicesettings.DeviceSettingsRoute
import com.callbridge.app.ui.login.LoginRoute
import com.callbridge.app.ui.permissions.PermissionsRoute
import com.callbridge.app.ui.splash.SplashRoute

@Composable
fun AppNavHost(container: AppContainer, modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.SPLASH,
        modifier = modifier.fillMaxSize(),
    ) {
        composable(Routes.SPLASH) {
            SplashRoute(
                container = container,
                onDecide = { destination ->
                    navController.navigate(destination) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.LOGIN) {
            LoginRoute(
                container = container,
                onSignedIn = {
                    navController.navigate(Routes.DASHBOARD) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onAbout = { navController.navigate(Routes.ABOUT) },
            )
        }
        composable(Routes.DASHBOARD) {
            DashboardRoute(
                container = container,
                onOpenCallDetail = { callId -> navController.navigate(Routes.callDetail(callId)) },
                onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                onOpenCallActivity = { navController.navigate(Routes.CALL_ACTIVITY) },
                onOpenPairing = { navController.navigate(Routes.DEVICE_PAIRING) },
                onOpenSettings = { navController.navigate(Routes.DEVICE_SETTINGS) },
                onAbout = { navController.navigate(Routes.ABOUT) },
                onSignOut = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.DASHBOARD) { inclusive = true }
                    }
                },
            )
        }
        composable(Routes.PERMISSIONS) {
            PermissionsRoute(
                container = container,
                onDone = { navController.popBackStack() },
                onAbout = { navController.navigate(Routes.ABOUT) },
            )
        }
        composable(Routes.CALL_ACTIVITY) {
            CallActivityRoute(
                container = container,
                onOpenCallDetail = { callId -> navController.navigate(Routes.callDetail(callId)) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            Routes.CALL_DETAIL,
            arguments = listOf(navArgument("callId") { type = NavType.LongType }),
        ) { entry ->
            CallDetailRoute(
                container = container,
                callId = entry.arguments?.getLong("callId") ?: -1L,
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.DEVICE_PAIRING) {
            DevicePairingRoute(
                container = container,
                onDone = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.DEVICE_SETTINGS) {
            DeviceSettingsRoute(
                container = container,
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.ABOUT) {
            AboutRoute(
                container = container,
                onBack = { navController.popBackStack() },
            )
        }
    }
}

package com.callbridge.app.ui.navigation

data object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val DASHBOARD = "dashboard"
    const val PERMISSIONS = "permissions"
    const val CALL_ACTIVITY = "call_activity"
    const val CALL_DETAIL = "call_detail/{callId}"
    const val DEVICE_PAIRING = "device_pairing"
    const val DEVICE_SETTINGS = "device_settings"
    const val ABOUT = "about"

    fun callDetail(callId: Long): String = "call_detail/$callId"
}

package com.callbridge.app.ui.permissions

import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import com.callbridge.app.AppContainer
import com.callbridge.app.data.repository.PhoneGrants
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PermissionsUiState(
    val screeningRoleHeld: Boolean? = null,
    val phoneStateGranted: Boolean? = null,
    val contactsGranted: Boolean? = null,
    val outcome: String? = null,
)

class PermissionsViewModel(private val container: AppContainer) : ViewModel() {

    private val _ui = MutableStateFlow(PermissionsUiState())
    val ui = _ui.asStateFlow()

    fun refresh() {
        val context = container.context
        _ui.value = PermissionsUiState(
            screeningRoleHeld = PhoneGrants.screeningRoleHeld(context),
            phoneStateGranted = PhoneGrants.phoneStateGranted(context),
            contactsGranted = PhoneGrants.contactsGranted(context),
        )
    }

    fun setOutcome(message: String) {
        viewModelScope.launch {
            refresh()
            _ui.value = _ui.value.copy(outcome = message)
        }
    }

    fun roleRequestIntent(activity: Activity): Intent? {
        val roleManager = activity.getSystemService(RoleManager::class.java)
        if (roleManager == null || !roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
            setOutcome("Call screening role is not available on this device.")
            return null
        }
        return roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
    }
}

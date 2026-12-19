package com.callbridge.app.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callbridge.app.AppContainer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val signedIn: Boolean = false,
)

class LoginViewModel(private val container: AppContainer) : ViewModel() {

    private val _ui = MutableStateFlow(LoginUiState())
    val ui = _ui.asStateFlow()

    fun onEmailChange(value: String) = _ui.update { it.copy(email = value, error = null) }

    fun onPasswordChange(value: String) = _ui.update { it.copy(password = value, error = null) }

    fun submit() {
        val current = _ui.value
        if (current.loading) return
        if (!current.email.contains('@') || current.email.length < 5) {
            _ui.update { it.copy(error = "Enter a valid email address.") }
            return
        }
        if (current.password.length < 6) {
            _ui.update { it.copy(error = "Password must be at least 6 characters.") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(loading = true, error = null) }
            delay(600)
            container.session.signIn(current.email.trim())
            _ui.update { it.copy(loading = false, signedIn = true) }
        }
    }
}

private inline fun MutableStateFlow<LoginUiState>.update(transform: (LoginUiState) -> LoginUiState) {
    value = transform(value)
}

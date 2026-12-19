package com.callbridge.app.data.repository

import com.callbridge.app.data.model.LoginSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class SessionRepository {

    private val _session = MutableStateFlow<LoginSession?>(null)
    val session: StateFlow<LoginSession?> = _session.asStateFlow()

    val signedIn = session.map { it != null }

    fun signIn(email: String): LoginSession {
        val account = LoginSession(
            email = email,
            displayName = email.substringBefore('@').replaceFirstChar { it.uppercase() },
        )
        _session.value = account
        return account
    }

    fun signOut() {
        _session.value = null
    }
}

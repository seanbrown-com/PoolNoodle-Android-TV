package nl.giejay.android.tv.immich.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import nl.giejay.android.tv.immich.shared.prefs.API_KEY
import nl.giejay.android.tv.immich.shared.prefs.AppPreferences
import nl.giejay.android.tv.immich.shared.prefs.DEBUG_MODE
import nl.giejay.android.tv.immich.shared.prefs.DISABLE_SSL_VERIFICATION
import nl.giejay.android.tv.immich.shared.prefs.HOST_NAME
import nl.giejay.android.tv.immich.shared.prefs.SCREENSAVER_ALBUMS
import nl.giejay.android.tv.immich.shared.prefs.SCREENSAVER_PEOPLE
import nl.giejay.android.tv.immich.shared.prefs.SESSION_TOKEN
import nl.giejay.android.tv.immich.shared.prefs.SessionStorageException
import javax.inject.Inject

data class LoginState(
    val server: String,
    val connected: Boolean,
    val busy: Boolean = false,
    val error: LoginError? = null,
    val openHome: Boolean = false,
    val signedOut: Boolean = false,
)

@HiltViewModel
class EmailLoginViewModel @Inject constructor(
    private val preferences: AppPreferences,
    private val sessions: PasswordSessions,
) : ViewModel() {
    private val state = MutableStateFlow(LoginState(preferences.hostName, preferences.isLoggedIn()))
    val uiState = state.asStateFlow()

    fun signIn(address: String, email: String, password: String) {
        if (state.value.busy || state.value.connected) return
        val host = loginHost(address)
        if (host == null) {
            state.value = state.value.copy(error = LoginError.ADDRESS)
            return
        }
        state.value = state.value.copy(busy = true, error = null)
        viewModelScope.launch {
            sessions.login(host, email, password).fold(
                ifLeft = { state.value = state.value.copy(busy = false, error = it) },
                ifRight = { token -> rememberSession(host, token) },
            )
        }
    }

    private suspend fun rememberSession(host: String, token: String) {
        preferences.save(API_KEY, "")
        preferences.save(HOST_NAME, host)
        preferences.save(DEBUG_MODE, false)
        preferences.save(DISABLE_SSL_VERIFICATION, false)
        try {
            preferences.save(SESSION_TOKEN, token)
            preferences.save(SCREENSAVER_ALBUMS, emptySet())
            preferences.save(SCREENSAVER_PEOPLE, emptySet())
            state.value = state.value.copy(openHome = true)
        } catch (_: SessionStorageException) {
            sessions.logout(host, token)
            state.value = state.value.copy(busy = false, error = LoginError.STORAGE)
        }
    }

    fun signOut() {
        if (state.value.busy) return
        state.value = state.value.copy(busy = true)
        val token = preferences.get(SESSION_TOKEN)
        preferences.save(SESSION_TOKEN, "")
        preferences.save(API_KEY, "")
        preferences.save(HOST_NAME, "")
        viewModelScope.launch {
            if (token.isNotEmpty()) sessions.logout(state.value.server, token)
            state.value = state.value.copy(signedOut = true)
        }
    }
}

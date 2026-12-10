package io.github.dkoller.androidvibe.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.dkoller.androidvibe.auth.AuthClient
import io.github.dkoller.androidvibe.auth.AuthResult
import io.github.dkoller.androidvibe.auth.UserProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface HelloState {
    data object Loading : HelloState
    data class SignedOut(val message: String?) : HelloState
    data class SignedIn(val profile: UserProfile) : HelloState
}

class HelloViewModel(private val auth: AuthClient) : ViewModel() {
    private val _state = MutableStateFlow<HelloState>(HelloState.Loading)
    val state: StateFlow<HelloState> = _state.asStateFlow()
    private var started = false
    private var signInJob: Job? = null

    fun start() {
        if (started) return
        started = true
        viewModelScope.launch { _state.value = toState(auth.signInSilently(), silent = true) }
    }

    fun onSignInClicked() {
        if (signInJob?.isActive == true) return // sheet already open: ignore extra taps
        signInJob = viewModelScope.launch { _state.value = toState(auth.signIn(), silent = false) }
    }

    fun onSignOutClicked() {
        signInJob?.cancel() // a late sign-in result must not undo the sign-out
        viewModelScope.launch {
            auth.signOut()
            _state.value = HelloState.SignedOut(null)
        }
    }

    private fun toState(result: AuthResult, silent: Boolean): HelloState = when (result) {
        is AuthResult.Success -> HelloState.SignedIn(result.profile)
        AuthResult.NotConfigured -> HelloState.SignedOut("Google sign-in isn't set up yet.")
        AuthResult.Cancelled -> HelloState.SignedOut(null)
        AuthResult.NoAccount ->
            HelloState.SignedOut(if (silent) null else "No Google account found on this phone.")
        is AuthResult.Failed ->
            HelloState.SignedOut(if (silent) null else "Sign-in failed: ${result.reason}")
    }
}

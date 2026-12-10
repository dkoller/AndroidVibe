package io.github.dkoller.androidvibe.auth

sealed interface AuthResult {
    data class Success(val profile: UserProfile) : AuthResult
    data object Cancelled : AuthResult
    data object NoAccount : AuthResult
    data object NotConfigured : AuthResult
    data class Failed(val reason: String) : AuthResult
}

interface AuthClient {
    /** Signs in without UI if an account was authorized before. */
    suspend fun signInSilently(): AuthResult

    /** Shows the "Sign in with Google" sheet. */
    suspend fun signIn(): AuthResult

    suspend fun signOut()
}

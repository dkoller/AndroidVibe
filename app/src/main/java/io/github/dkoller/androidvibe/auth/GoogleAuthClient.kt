package io.github.dkoller.androidvibe.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialOption
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/**
 * Sign in with Google through Android's Credential Manager.
 * [context] must return the Activity currently on screen (the sign-in sheet is shown over it).
 */
class GoogleAuthClient(
    private val context: () -> Context,
    private val webClientId: String,
) : AuthClient {

    override suspend fun signInSilently(): AuthResult {
        if (webClientId.isBlank()) return AuthResult.NotConfigured
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setAutoSelectEnabled(true)
            .setServerClientId(webClientId)
            .build()
        return request(option)
    }

    override suspend fun signIn(): AuthResult {
        if (webClientId.isBlank()) return AuthResult.NotConfigured
        return request(GetSignInWithGoogleOption.Builder(webClientId).build())
    }

    override suspend fun signOut() {
        try {
            CredentialManager.create(context()).clearCredentialState(ClearCredentialStateRequest())
        } catch (_: ClearCredentialException) {
            // Nothing to clear or provider unavailable: the app is signed out either way.
        }
    }

    private suspend fun request(option: CredentialOption): AuthResult {
        val ctx = context()
        return try {
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val credential = CredentialManager.create(ctx).getCredential(ctx, request).credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val google = GoogleIdTokenCredential.createFrom(credential.data)
                AuthResult.Success(
                    UserProfile(
                        email = google.id,
                        displayName = google.displayName,
                        photoUrl = google.profilePictureUri?.toString(),
                    )
                )
            } else {
                AuthResult.Failed("unexpected credential")
            }
        } catch (e: GetCredentialException) {
            mapGetCredentialException(e)
        } catch (_: GoogleIdTokenParsingException) {
            AuthResult.Failed("couldn't read the Google account")
        }
    }
}

internal fun mapGetCredentialException(e: GetCredentialException): AuthResult = when (e) {
    is GetCredentialCancellationException -> AuthResult.Cancelled
    is NoCredentialException -> AuthResult.NoAccount
    else -> AuthResult.Failed(e.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: "unknown error")
}

package io.github.dkoller.androidvibe.auth

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.NoCredentialException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GoogleAuthClientTest {
    @Test
    fun `cancellation maps to Cancelled`() {
        assertEquals(AuthResult.Cancelled, mapGetCredentialException(GetCredentialCancellationException()))
    }

    @Test
    fun `no credential maps to NoAccount`() {
        assertEquals(AuthResult.NoAccount, mapGetCredentialException(NoCredentialException()))
    }

    @Test
    fun `other errors map to Failed with message`() {
        assertEquals(AuthResult.Failed("boom"), mapGetCredentialException(GetCredentialUnknownException("boom")))
    }

    @Test
    fun `other errors without message map to Failed unknown error`() {
        assertEquals(AuthResult.Failed("unknown error"), mapGetCredentialException(GetCredentialUnknownException(null)))
    }

    @Test
    fun `blank web client id returns NotConfigured`() = runTest {
        val client = GoogleAuthClient(context = { error("must not touch Credential Manager") }, webClientId = " ")
        assertEquals(AuthResult.NotConfigured, client.signIn())
        assertEquals(AuthResult.NotConfigured, client.signInSilently())
    }
}

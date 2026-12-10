package io.github.dkoller.androidvibe.ui

import io.github.dkoller.androidvibe.auth.AuthClient
import io.github.dkoller.androidvibe.auth.AuthResult
import io.github.dkoller.androidvibe.auth.UserProfile
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeAuthClient(
    silent: List<AuthResult> = emptyList(),
    interactive: List<AuthResult> = emptyList(),
    /** When set, signIn() waits for it, like a sign-in sheet that is still open. */
    val signInGate: CompletableDeferred<Unit>? = null,
) : AuthClient {
    val silentQueue = ArrayDeque(silent)
    val interactiveQueue = ArrayDeque(interactive)
    var signOutCalls = 0

    override suspend fun signInSilently() = silentQueue.removeFirst()
    override suspend fun signIn(): AuthResult {
        signInGate?.await()
        return interactiveQueue.removeFirst()
    }
    override suspend fun signOut() { signOutCalls++ }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HelloViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val ada = UserProfile("ada@x.ch", "Ada Lovelace", null)

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `state starts Loading`() {
        assertEquals(HelloState.Loading, HelloViewModel(FakeAuthClient()).state.value)
    }

    @Test
    fun `start with silent success shows SignedIn`() = runTest(dispatcher) {
        val vm = HelloViewModel(FakeAuthClient(silent = listOf(AuthResult.Success(ada))))
        vm.start(); advanceUntilIdle()
        assertEquals(HelloState.SignedIn(ada), vm.state.value)
    }

    @Test
    fun `start with silent failure shows SignedOut without message`() = runTest(dispatcher) {
        for (r in listOf(AuthResult.Cancelled, AuthResult.NoAccount, AuthResult.Failed("x"))) {
            val vm = HelloViewModel(FakeAuthClient(silent = listOf(r)))
            vm.start(); advanceUntilIdle()
            assertEquals("for $r", HelloState.SignedOut(null), vm.state.value)
        }
    }

    @Test
    fun `start not configured shows setup message`() = runTest(dispatcher) {
        val vm = HelloViewModel(FakeAuthClient(silent = listOf(AuthResult.NotConfigured)))
        vm.start(); advanceUntilIdle()
        assertEquals(HelloState.SignedOut("Google sign-in isn't set up yet."), vm.state.value)
    }

    private suspend fun kotlinx.coroutines.test.TestScope.signedOutVm(vararg interactive: AuthResult): HelloViewModel {
        val vm = HelloViewModel(FakeAuthClient(silent = listOf(AuthResult.NoAccount), interactive = interactive.toList()))
        vm.start(); advanceUntilIdle()
        return vm
    }

    @Test
    fun `sign in cancelled shows SignedOut with null message`() = runTest(dispatcher) {
        val vm = signedOutVm(AuthResult.Cancelled)
        vm.onSignInClicked(); advanceUntilIdle()
        assertEquals(HelloState.SignedOut(null), vm.state.value)
    }

    @Test
    fun `sign in with no account shows no-account message`() = runTest(dispatcher) {
        val vm = signedOutVm(AuthResult.NoAccount)
        vm.onSignInClicked(); advanceUntilIdle()
        assertEquals(HelloState.SignedOut("No Google account found on this phone."), vm.state.value)
    }

    @Test
    fun `sign in not configured shows setup message`() = runTest(dispatcher) {
        val vm = signedOutVm(AuthResult.NotConfigured)
        vm.onSignInClicked(); advanceUntilIdle()
        assertEquals(HelloState.SignedOut("Google sign-in isn't set up yet."), vm.state.value)
    }

    @Test
    fun `sign in failure shows reason and allows retry`() = runTest(dispatcher) {
        val vm = signedOutVm(AuthResult.Failed("offline"), AuthResult.Success(ada))
        vm.onSignInClicked(); advanceUntilIdle()
        assertEquals(HelloState.SignedOut("Sign-in failed: offline"), vm.state.value)
        vm.onSignInClicked(); advanceUntilIdle()
        assertEquals(HelloState.SignedIn(ada), vm.state.value)
    }

    @Test
    fun `sign out calls client and shows SignedOut null`() = runTest(dispatcher) {
        val client = FakeAuthClient(silent = listOf(AuthResult.Success(ada)))
        val vm = HelloViewModel(client)
        vm.start(); advanceUntilIdle()
        vm.onSignOutClicked(); advanceUntilIdle()
        assertEquals(1, client.signOutCalls)
        assertEquals(HelloState.SignedOut(null), vm.state.value)
    }

    @Test
    fun `start twice signs in silently only once`() = runTest(dispatcher) {
        val client = FakeAuthClient(silent = listOf(AuthResult.Success(ada)))
        val vm = HelloViewModel(client)
        vm.start(); vm.start(); advanceUntilIdle()
        assertTrue(client.silentQueue.isEmpty())
        assertEquals(HelloState.SignedIn(ada), vm.state.value)
    }

    @Test
    fun `double tap on sign in starts only one sign-in`() = runTest(dispatcher) {
        val client = FakeAuthClient(
            silent = listOf(AuthResult.NoAccount),
            interactive = listOf(AuthResult.Success(ada), AuthResult.Cancelled),
        )
        val vm = HelloViewModel(client)
        vm.start(); advanceUntilIdle()
        vm.onSignInClicked(); vm.onSignInClicked(); advanceUntilIdle()
        assertEquals(HelloState.SignedIn(ada), vm.state.value)
        assertEquals(1, client.interactiveQueue.size)
    }

    @Test
    fun `sign out while sign-in is open stays signed out`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        val client = FakeAuthClient(
            silent = listOf(AuthResult.NoAccount),
            interactive = listOf(AuthResult.Success(ada)),
            signInGate = gate,
        )
        val vm = HelloViewModel(client)
        vm.start(); advanceUntilIdle()
        vm.onSignInClicked(); advanceUntilIdle()
        vm.onSignOutClicked(); advanceUntilIdle()
        gate.complete(Unit); advanceUntilIdle()
        assertEquals(HelloState.SignedOut(null), vm.state.value)
    }
}

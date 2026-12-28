
package com.logmytravel.presentation.authentication

import com.logmytravel.core.identity.AccountType
import com.logmytravel.core.identity.AuthenticationError
import com.logmytravel.core.identity.AuthenticationOperationResult
import com.logmytravel.core.identity.AuthenticationResult
import com.logmytravel.core.identity.SessionRestorationResult
import com.logmytravel.core.identity.UserSession
import com.logmytravel.domain.repository.AuthenticationRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AuthenticationViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun teardown() {
        Dispatchers.resetMain()
    }

    private class FakeAuthenticationRepository : AuthenticationRepository {
        var restoreSessionResult: SessionRestorationResult? = null
        var restoreSessionCalls = 0
        var restoreSessionGate: CompletableDeferred<Unit>? = null
        var signInCalls = 0
        var signInGate: CompletableDeferred<Unit>? = null
        val sessionFlow = MutableStateFlow<UserSession?>(null)

        var signInResult: AuthenticationResult =
            AuthenticationResult.Failure(
                AuthenticationError.UNKNOWN_ERROR,
            )

        var signOutResult: AuthenticationOperationResult =
            AuthenticationOperationResult.Success

        var selectTenantResult: AuthenticationResult =
            AuthenticationResult.Failure(
                AuthenticationError.UNKNOWN_ERROR,
            )

        override suspend fun restoreSession(): SessionRestorationResult {
            restoreSessionCalls++

            // Mantém a restauração suspensa quando o teste solicitar.
            restoreSessionGate?.await()

            val session = sessionFlow.value

            return restoreSessionResult ?: run {
                val session = sessionFlow.value

                if (session == null) {
                    SessionRestorationResult.NoSession
                } else {
                    SessionRestorationResult.Success(session)
                }
            }
        }

        override suspend fun signIn(
            email: String,
            password: String,
        ): AuthenticationResult {
            signInCalls++

            // Permite manter o login suspenso durante o teste.
            signInGate?.await()

            return signInResult
        }

        override suspend fun signOut(): AuthenticationOperationResult {
            // O logout local sempre encerra a sessão,
            // mesmo quando o provedor remoto apresenta falha.
            sessionFlow.value = null

            return signOutResult
        }

        override fun observeSession(): Flow<UserSession?> = sessionFlow

        override suspend fun selectTenant(tenantId: String): AuthenticationResult {
            if (selectTenantResult is AuthenticationResult.Success) {
                sessionFlow.value =
                    (selectTenantResult as AuthenticationResult.Success).session
            }

            return selectTenantResult
        }
    }

    private fun createSession(
        tenantId: String = "tenant-123",
        accountType: AccountType = AccountType.INDIVIDUAL,
    ) = UserSession(
        userId = "user-123",
        tenantId = tenantId,
        accountType = accountType,
    )

    @Test
    fun shouldRestoreExistingSession() =
        runTest(testDispatcher) {
            val repository = FakeAuthenticationRepository()
            val session = createSession()

            repository.sessionFlow.value = session

            val viewModel = AuthenticationViewModel(repository)

            advanceUntilIdle()

            val state = viewModel.uiState.value

            assertFalse(state.isLoading)
            assertTrue(state.isAuthenticated)
            assertEquals(session, state.session)
            assertNull(state.error)
        }

    @Test
    fun shouldRestoreSessionInOfflineMode() =
        runTest(testDispatcher) {
            val repository = FakeAuthenticationRepository()
            val session = createSession()

            repository.restoreSessionResult =
                SessionRestorationResult.Offline(session)

            val viewModel = AuthenticationViewModel(repository)

            advanceUntilIdle()

            val state = viewModel.uiState.value

            assertFalse(state.isLoading)
            assertTrue(state.isAuthenticated)
            assertTrue(state.isAuthenticatedOffline)
            assertFalse(state.isAuthenticatedOnline)
            assertEquals(session, state.session)
            assertNull(state.error)
        }

    @Test
    fun shouldRemainUnauthenticatedWhenNoSessionExists() =
        runTest(testDispatcher) {
            val repository = FakeAuthenticationRepository()

            val viewModel = AuthenticationViewModel(repository)

            advanceUntilIdle()

            val state = viewModel.uiState.value

            assertFalse(state.isLoading)
            assertFalse(state.isAuthenticated)
            assertTrue(state.isUnauthenticated)
            assertNull(state.session)
        }

    @Test
    fun shouldSignInSuccessfully() =
        runTest(testDispatcher) {
            val repository = FakeAuthenticationRepository()
            val session = createSession()

            repository.signInResult =
                AuthenticationResult.Success(session)

            val viewModel = AuthenticationViewModel(repository)

            advanceUntilIdle()

            viewModel.signIn(
                email = "user@example.com",
                password = "test-password",
            )

            advanceUntilIdle()

            val state = viewModel.uiState.value

            assertFalse(state.isLoading)
            assertTrue(state.isAuthenticated)
            assertEquals(session, state.session)
            assertNull(state.error)
        }

    @Test
    fun shouldPreservePreviousSessionWhenTenantAccessIsDenied() =
        runTest(testDispatcher) {
            val repository = FakeAuthenticationRepository()

            val previousSession =
                createSession(
                    tenantId = "tenant-123",
                    accountType = AccountType.CORPORATE,
                )

            repository.sessionFlow.value = previousSession

            repository.selectTenantResult =
                AuthenticationResult.Failure(
                    AuthenticationError.TENANT_ACCESS_DENIED,
                )

            val viewModel = AuthenticationViewModel(repository)

            advanceUntilIdle()

            viewModel.selectTenant("tenant-999")

            advanceUntilIdle()

            val state = viewModel.uiState.value

            assertFalse(state.isLoading)
            assertTrue(state.isAuthenticated)
            assertEquals(previousSession, state.session)
            assertEquals(
                "Você não possui acesso a este ambiente.",
                state.error,
            )
        }

    @Test
    fun shouldChangeTenantSuccessfully() =
        runTest(testDispatcher) {
            val repository = FakeAuthenticationRepository()

            val previousSession = createSession()

            val newSession =
                createSession(
                    tenantId = "tenant-999",
                    accountType = AccountType.CORPORATE,
                )

            repository.sessionFlow.value = previousSession

            repository.selectTenantResult =
                AuthenticationResult.Success(newSession)

            val viewModel = AuthenticationViewModel(repository)

            advanceUntilIdle()

            viewModel.selectTenant("tenant-999")

            advanceUntilIdle()

            val state = viewModel.uiState.value

            assertFalse(state.isLoading)
            assertEquals(newSession, state.session)
            assertNull(state.error)
        }

    @Test
    fun shouldSignOutSuccessfully() =
        runTest(testDispatcher) {
            val repository = FakeAuthenticationRepository()

            repository.sessionFlow.value = createSession()

            val viewModel = AuthenticationViewModel(repository)

            advanceUntilIdle()

            viewModel.signOut()

            advanceUntilIdle()

            val state = viewModel.uiState.value

            assertFalse(state.isLoading)
            assertFalse(state.isAuthenticated)
            assertTrue(state.isUnauthenticated)
            assertNull(state.session)
            assertNull(state.error)
        }

    @Test
    fun shouldClearLocalSessionWhenSignOutFails() =
        runTest(testDispatcher) {
            val repository = FakeAuthenticationRepository()
            val session = createSession()

            repository.sessionFlow.value = session

            repository.signOutResult =
                AuthenticationOperationResult.Failure(
                    AuthenticationError.NETWORK_ERROR,
                )

            val viewModel = AuthenticationViewModel(repository)

            advanceUntilIdle()

            viewModel.signOut()

            advanceUntilIdle()

            val state = viewModel.uiState.value

            assertFalse(state.isLoading)
            assertFalse(state.isAuthenticated)
            assertTrue(state.isUnauthenticated)
            assertNull(state.session)
            assertNotNull(state.error)
        }

    @Test
    fun shouldIgnoreSecondSignInWhileFirstIsRunning() =
        runTest {
            val repository = FakeAuthenticationRepository()
            val gate = CompletableDeferred<Unit>()

            repository.signInGate = gate

            val viewModel = AuthenticationViewModel(repository)

            // Solicita dois logins antes de liberar o primeiro.
            viewModel.signIn("usuario@email.com", "senha123")
            viewModel.signIn("outro@email.com", "senha456")

            // Executa as coroutines pendentes.
            runCurrent()

            // Somente a primeira operação deve chegar ao repositório.
            assertEquals(1, repository.signInCalls)

            // Libera o primeiro login.
            gate.complete(Unit)

            advanceUntilIdle()

            assertEquals(1, repository.signInCalls)
        }

    @Test
    fun shouldPreserveExistingSessionWhenSignInFails() =
        runTest {
            val repository = FakeAuthenticationRepository()

            val existingSession =
                UserSession(
                    userId = "user-123",
                    tenantId = "tenant-123",
                    accountType = AccountType.INDIVIDUAL,
                )

            repository.sessionFlow.value = existingSession

            repository.signInResult =
                AuthenticationResult.Failure(
                    AuthenticationError.INVALID_CREDENTIALS,
                )

            val viewModel = AuthenticationViewModel(repository)

            advanceUntilIdle()

            viewModel.signIn("usuario@email.com", "senha-incorreta")

            advanceUntilIdle()

            val state = viewModel.uiState.value

            assertEquals(existingSession, state.session)
            assertFalse(state.isLoading)
            assertEquals("E-mail ou senha inválidos.", state.error)
        }

    @Test
    fun shouldBlockSignInWhileSessionIsBeingRestored() =
        runTest {
            val repository = FakeAuthenticationRepository()
            val gate = CompletableDeferred<Unit>()

            repository.restoreSessionGate = gate

            val viewModel = AuthenticationViewModel(repository)

            // Inicia a restauração, mas mantém a operação suspensa.
            runCurrent()

            assertEquals(1, repository.restoreSessionCalls)
            assertTrue(viewModel.uiState.value.isLoading)

            // Tenta fazer login durante a restauração.
            viewModel.signIn(
                email = "user@example.com",
                password = "test-password",
            )

            runCurrent()

            // O login não deve chegar ao repositório.
            assertEquals(0, repository.signInCalls)
            assertTrue(viewModel.uiState.value.isLoading)

            // Libera a restauração.
            gate.complete(Unit)

            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isLoading)
            assertTrue(viewModel.uiState.value.isUnauthenticated)

            // Agora o login pode ser solicitado normalmente.
            viewModel.signIn(
                email = "user@example.com",
                password = "test-password",
            )

            advanceUntilIdle()

            assertEquals(1, repository.signInCalls)
        }

    @Test
    fun shouldReportNetworkErrorWhenSessionRestorationFails() =
        runTest {
            val repository = FakeAuthenticationRepository()

            repository.restoreSessionResult =
                SessionRestorationResult.Failure(
                    AuthenticationError.NETWORK_ERROR,
                )

            val viewModel = AuthenticationViewModel(repository)

            advanceUntilIdle()

            val state = viewModel.uiState.value

            assertFalse(state.isLoading)
            assertFalse(state.isAuthenticated)
            assertNull(state.session)

            assertEquals(
                "Falha de conexão. Verifique sua internet.",
                state.error,
            )
        }
}

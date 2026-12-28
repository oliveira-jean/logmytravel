package com.logmytravel.data.authentication

import com.logmytravel.core.identity.AccountType
import com.logmytravel.core.identity.AuthenticationError
import com.logmytravel.core.identity.AuthenticationOperationResult
import com.logmytravel.core.identity.AuthenticationResult
import com.logmytravel.core.identity.IdentityProviderIdentity
import com.logmytravel.core.identity.PersistedAuthenticationSession
import com.logmytravel.core.identity.SessionRestorationResult
import com.logmytravel.core.identity.UserSession
import com.logmytravel.domain.repository.AuthenticationSessionStore
import com.logmytravel.domain.service.AuthenticationBackend
import com.logmytravel.domain.service.BackendAuthenticationResult
import com.logmytravel.domain.service.EventClock
import com.logmytravel.domain.service.IdentityProvider
import com.logmytravel.domain.service.IdentityProviderError
import com.logmytravel.domain.service.IdentityProviderResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class DefaultAuthenticationRepositoryTest {
    private companion object {
        const val NOW = 1_735_689_600_000L
        const val USER_ID = "11111111-1111-1111-1111-111111111111"
        const val TENANT_ID = "22222222-2222-2222-2222-222222222222"
        const val TOKEN = "test-id-token"
    }

    private class FakeIdentityProvider : IdentityProvider {
        val identity = MutableStateFlow<IdentityProviderIdentity?>(null)

        var tokenResult: IdentityProviderResult =
            IdentityProviderResult.Success(USER_ID, TOKEN)

        var signInResult: IdentityProviderResult =
            IdentityProviderResult.Success(USER_ID, TOKEN)

        override suspend fun signIn(
            email: String,
            password: String,
        ): IdentityProviderResult = signInResult

        override suspend fun getIdToken(forceRefresh: Boolean): IdentityProviderResult = tokenResult

        override fun observeIdentity(): Flow<IdentityProviderIdentity?> = identity.asStateFlow()

        override suspend fun signOut() {
            identity.value = null
        }
    }

    private class FakeAuthenticationBackend : AuthenticationBackend {
        var authenticateResult: BackendAuthenticationResult =
            BackendAuthenticationResult.Success(
                UserSession(USER_ID, TENANT_ID, AccountType.INDIVIDUAL),
            )

        var selectTenantResult: BackendAuthenticationResult =
            authenticateResult

        override suspend fun authenticate(idToken: String): BackendAuthenticationResult = authenticateResult

        override suspend fun selectTenant(
            idToken: String,
            tenantId: String,
        ): BackendAuthenticationResult = selectTenantResult
    }

    private class FakeSessionStore : AuthenticationSessionStore {
        private val state =
            MutableStateFlow<PersistedAuthenticationSession?>(null)

        override fun observeSession(): Flow<PersistedAuthenticationSession?> = state.asStateFlow()

        override suspend fun saveSession(session: PersistedAuthenticationSession) {
            state.value = session
        }

        override suspend fun clearSession() {
            state.value = null
        }

        fun currentSession(): PersistedAuthenticationSession? = state.value

        fun seed(session: PersistedAuthenticationSession) {
            state.value = session
        }
    }

    private fun createSession(
        userId: String = USER_ID,
        tenantId: String = TENANT_ID,
    ) = UserSession(
        userId = userId,
        tenantId = tenantId,
        accountType = AccountType.INDIVIDUAL,
    )

    private fun createPersistedSession(session: UserSession = createSession()) =
        PersistedAuthenticationSession(
            session = session,
            lastValidatedAt = NOW - 1_000L,
        )

    private class Fixture(
        currentTime: Long = NOW,
    ) {
        val identityProvider = FakeIdentityProvider()
        val backend = FakeAuthenticationBackend()
        val store = FakeSessionStore()
        val clock = EventClock { currentTime }

        val repository =
            DefaultAuthenticationRepository(
                identityProvider = identityProvider,
                authenticationBackend = backend,
                sessionStore = store,
                clock = clock,
            )
    }

    @Test
    fun shouldRestoreSessionOnlineAndPersistBackendSession() =
        runTest {
            val fixture = Fixture()
            val session = createSession()

            fixture.identityProvider.identity.value =
                IdentityProviderIdentity(USER_ID)

            fixture.backend.authenticateResult =
                BackendAuthenticationResult.Success(session)

            val result = fixture.repository.restoreSession()

            assertEquals(SessionRestorationResult.Success(session), result)
            assertEquals(
                PersistedAuthenticationSession(session, NOW),
                fixture.store.currentSession(),
            )
        }

    @Test
    fun shouldRestoreCachedSessionWhenIdentityProviderIsOffline() =
        runTest {
            val fixture = Fixture()
            val session = createSession()

            fixture.identityProvider.identity.value =
                IdentityProviderIdentity(USER_ID)

            fixture.identityProvider.tokenResult =
                IdentityProviderResult.Failure(
                    IdentityProviderError.NETWORK_ERROR,
                )

            fixture.store.seed(createPersistedSession(session))

            val result = fixture.repository.restoreSession()

            assertEquals(SessionRestorationResult.Offline(session), result)
        }

    @Test
    fun shouldReturnNetworkFailureWhenOfflineWithoutCachedSession() =
        runTest {
            val fixture = Fixture()

            fixture.identityProvider.identity.value =
                IdentityProviderIdentity(USER_ID)

            fixture.identityProvider.tokenResult =
                IdentityProviderResult.Failure(
                    IdentityProviderError.NETWORK_ERROR,
                )

            val result = fixture.repository.restoreSession()

            assertEquals(
                SessionRestorationResult.Failure(
                    AuthenticationError.NETWORK_ERROR,
                ),
                result,
            )
        }

    @Test
    fun shouldClearCachedSessionWhenIdentityDoesNotExist() =
        runTest {
            val fixture = Fixture()
            fixture.store.seed(createPersistedSession())

            fixture.identityProvider.identity.value = null

            val result = fixture.repository.restoreSession()

            assertEquals(SessionRestorationResult.NoSession, result)
            assertNull(fixture.store.currentSession())
        }

    @Test
    fun shouldNotUseCachedSessionFromAnotherUser() =
        runTest {
            val fixture = Fixture()

            fixture.identityProvider.identity.value =
                IdentityProviderIdentity(USER_ID)

            fixture.identityProvider.tokenResult =
                IdentityProviderResult.Failure(
                    IdentityProviderError.NETWORK_ERROR,
                )

            fixture.store.seed(
                createPersistedSession(
                    createSession(
                        userId = "33333333-3333-3333-3333-333333333333",
                    ),
                ),
            )

            val result = fixture.repository.restoreSession()

            assertEquals(
                SessionRestorationResult.Failure(
                    AuthenticationError.NETWORK_ERROR,
                ),
                result,
            )
        }

    @Test
    fun shouldNotPersistSessionWhenBackendDeniesAccess() =
        runTest {
            val fixture = Fixture()

            fixture.identityProvider.identity.value =
                IdentityProviderIdentity(USER_ID)

            fixture.store.seed(createPersistedSession())

            fixture.backend.authenticateResult =
                BackendAuthenticationResult.Failure(
                    AuthenticationError.TENANT_ACCESS_DENIED,
                )

            val result = fixture.repository.restoreSession()

            assertEquals(
                SessionRestorationResult.Failure(
                    AuthenticationError.TENANT_ACCESS_DENIED,
                ),
                result,
            )
            assertNull(fixture.store.currentSession())
        }

    @Test
    fun shouldClearCachedSessionWhenIdentityProviderReportsExpiredSession() =
        runTest {
            val fixture = Fixture()

            fixture.identityProvider.identity.value =
                IdentityProviderIdentity(USER_ID)

            fixture.identityProvider.tokenResult =
                IdentityProviderResult.Failure(
                    IdentityProviderError.SESSION_EXPIRED,
                )

            fixture.store.seed(createPersistedSession())

            val result = fixture.repository.restoreSession()

            assertEquals(
                SessionRestorationResult.Failure(
                    AuthenticationError.SESSION_EXPIRED,
                ),
                result,
            )

            assertNull(fixture.store.currentSession())
        }

    @Test
    fun shouldClearCachedSessionWhenIdentityTokenBelongsToAnotherUser() =
        runTest {
            val fixture = Fixture()

            fixture.identityProvider.identity.value =
                IdentityProviderIdentity(USER_ID)

            fixture.identityProvider.tokenResult =
                IdentityProviderResult.Success(
                    userId = "33333333-3333-3333-3333-333333333333",
                    idToken = TOKEN,
                )

            fixture.store.seed(createPersistedSession())

            val result = fixture.repository.restoreSession()

            assertEquals(
                SessionRestorationResult.Failure(
                    AuthenticationError.TENANT_ACCESS_DENIED,
                ),
                result,
            )

            assertNull(fixture.store.currentSession())
        }

    @Test
    fun shouldAcceptCachedSessionAtExactSevenDayLimit() =
        runTest {
            val fixture = Fixture()
            val session = createSession()

            fixture.identityProvider.identity.value =
                IdentityProviderIdentity(USER_ID)

            fixture.identityProvider.tokenResult =
                IdentityProviderResult.Failure(
                    IdentityProviderError.NETWORK_ERROR,
                )

            fixture.store.seed(
                PersistedAuthenticationSession(
                    session = session,
                    lastValidatedAt = NOW - 7L * 24 * 60 * 60 * 1000,
                ),
            )

            val result = fixture.repository.restoreSession()

            assertEquals(SessionRestorationResult.Offline(session), result)
        }

    @Test
    fun shouldRejectCachedSessionOlderThanSevenDays() =
        runTest {
            val fixture = Fixture()

            fixture.identityProvider.identity.value =
                IdentityProviderIdentity(USER_ID)

            fixture.identityProvider.tokenResult =
                IdentityProviderResult.Failure(
                    IdentityProviderError.NETWORK_ERROR,
                )

            fixture.store.seed(
                PersistedAuthenticationSession(
                    session = createSession(),
                    lastValidatedAt = NOW - (7L * 24 * 60 * 60 * 1000) - 1L,
                ),
            )

            val result = fixture.repository.restoreSession()

            assertEquals(
                SessionRestorationResult.Failure(
                    AuthenticationError.NETWORK_ERROR,
                ),
                result,
            )
            assertNull(fixture.store.currentSession())
        }

    @Test
    fun shouldRejectCachedSessionWithZeroTimestamp() =
        runTest {
            val fixture = Fixture()

            fixture.identityProvider.identity.value =
                IdentityProviderIdentity(USER_ID)

            fixture.identityProvider.tokenResult =
                IdentityProviderResult.Failure(
                    IdentityProviderError.NETWORK_ERROR,
                )

            fixture.store.seed(
                PersistedAuthenticationSession(
                    session = createSession(),
                    lastValidatedAt = 0L,
                ),
            )

            val result = fixture.repository.restoreSession()

            assertEquals(
                SessionRestorationResult.Failure(
                    AuthenticationError.NETWORK_ERROR,
                ),
                result,
            )
            assertNull(fixture.store.currentSession())
        }

    @Test
    fun shouldRejectCachedSessionWithNegativeTimestamp() =
        runTest {
            val fixture = Fixture()

            fixture.identityProvider.identity.value =
                IdentityProviderIdentity(USER_ID)

            fixture.identityProvider.tokenResult =
                IdentityProviderResult.Failure(
                    IdentityProviderError.NETWORK_ERROR,
                )

            fixture.store.seed(
                PersistedAuthenticationSession(
                    session = createSession(),
                    lastValidatedAt = -1L,
                ),
            )

            val result = fixture.repository.restoreSession()

            assertEquals(
                SessionRestorationResult.Failure(
                    AuthenticationError.NETWORK_ERROR,
                ),
                result,
            )
            assertNull(fixture.store.currentSession())
        }

    @Test
    fun shouldRejectCachedSessionWithFutureTimestamp() =
        runTest {
            val fixture = Fixture()

            fixture.identityProvider.identity.value =
                IdentityProviderIdentity(USER_ID)

            fixture.identityProvider.tokenResult =
                IdentityProviderResult.Failure(
                    IdentityProviderError.NETWORK_ERROR,
                )

            fixture.store.seed(
                PersistedAuthenticationSession(
                    session = createSession(),
                    lastValidatedAt = NOW + 1L,
                ),
            )

            val result = fixture.repository.restoreSession()

            assertEquals(
                SessionRestorationResult.Failure(
                    AuthenticationError.NETWORK_ERROR,
                ),
                result,
            )
            assertNull(fixture.store.currentSession())
        }
}

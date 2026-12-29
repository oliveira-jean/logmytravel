package com.logmytravel.data.authentication

import com.logmytravel.core.identity.AuthenticationError
import com.logmytravel.core.identity.AuthenticationOperationResult
import com.logmytravel.core.identity.AuthenticationResult
import com.logmytravel.core.identity.PersistedAuthenticationSession
import com.logmytravel.core.identity.SessionRestorationResult
import com.logmytravel.core.identity.UserSession
import com.logmytravel.core.identity.UserSessionValidationResult
import com.logmytravel.core.identity.UserSessionValidator
import com.logmytravel.domain.repository.AuthenticationRepository
import com.logmytravel.domain.repository.AuthenticationSessionStore
import com.logmytravel.domain.service.AuthenticationBackend
import com.logmytravel.domain.service.BackendAuthenticationResult
import com.logmytravel.domain.service.EventClock
import com.logmytravel.domain.service.IdentityProvider
import com.logmytravel.domain.service.IdentityProviderError
import com.logmytravel.domain.service.IdentityProviderResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Implementação do repositório de autenticação.
 *
 * Coordena:
 * - Provedor externo de identidade.
 * - Autorização remota dos tenants.
 * - Persistência local da sessão autorizada.
 *
 * Tokens nunca são persistidos neste repositório.
 */
class DefaultAuthenticationRepository(
    private val identityProvider: IdentityProvider,
    private val authenticationBackend: AuthenticationBackend,
    private val sessionStore: AuthenticationSessionStore,
    private val clock: EventClock,
    private val maxOfflineSessionAgeMillis: Long = DEFAULT_MAX_OFFLINE_SESSION_AGE_MILLIS,
) : AuthenticationRepository {
    init {
        require(maxOfflineSessionAgeMillis > 0) {
            "Maximum offline session age must be positive."
        }
    }

    private companion object {
        const val DEFAULT_MAX_OFFLINE_SESSION_AGE_MILLIS = 7L * 24 * 60 * 60 * 1000
    }

    override suspend fun restoreSession(): SessionRestorationResult {
        return try {
            val identity = identityProvider.observeIdentity().first()

            if (identity == null) {
                sessionStore.clearSession()
                return SessionRestorationResult.NoSession
            }

            val cachedSession =
                sessionStore
                    .observeSession()
                    .first()
                    ?.takeIf { it.session.userId == identity.userId }

            when (val tokenResult = identityProvider.getIdToken()) {
                is IdentityProviderResult.Failure -> {
                    when (tokenResult.error) {
                        IdentityProviderError.NETWORK_ERROR -> {
                            offlineOrFailure(cachedSession)
                        }

                        IdentityProviderError.SESSION_EXPIRED,
                        IdentityProviderError.ACCOUNT_DISABLED,
                        IdentityProviderError.USER_NOT_FOUND,
                        IdentityProviderError.EMAIL_NOT_VERIFIED,
                        IdentityProviderError.INVALID_CREDENTIALS,
                            -> {
                            sessionStore.clearSession()

                            SessionRestorationResult.Failure(
                                tokenResult.error.toAuthenticationError(),
                            )
                        }

                        IdentityProviderError.TOO_MANY_REQUESTS,
                        IdentityProviderError.UNKNOWN_ERROR,
                            -> {
                            SessionRestorationResult.Failure(
                                tokenResult.error.toAuthenticationError(),
                            )
                        }
                    }
                }

                is IdentityProviderResult.Success -> {
                    if (tokenResult.userId != identity.userId) {
                        sessionStore.clearSession()

                        return SessionRestorationResult.Failure(
                            AuthenticationError.TENANT_ACCESS_DENIED,
                        )
                    }

                    when (
                        val result =
                            authenticationBackend.authenticate(
                                tokenResult.idToken,
                            )
                    ) {
                        is BackendAuthenticationResult.Failure -> {
                            when (result.error) {
                                AuthenticationError.NETWORK_ERROR -> {
                                    offlineOrFailure(cachedSession)
                                }

                                AuthenticationError.TENANT_ACCESS_DENIED,
                                AuthenticationError.SESSION_EXPIRED,
                                AuthenticationError.ACCOUNT_DISABLED,
                                AuthenticationError.USER_NOT_FOUND,
                                AuthenticationError.EMAIL_NOT_VERIFIED,
                                AuthenticationError.INVALID_CREDENTIALS,
                                    -> {
                                    sessionStore.clearSession()

                                    SessionRestorationResult.Failure(
                                        result.error,
                                    )
                                }

                                else -> {
                                    SessionRestorationResult.Failure(
                                        result.error,
                                    )
                                }
                            }
                        }

                        is BackendAuthenticationResult.Success -> {
                            if (!isValidSession(result.session)) {
                                sessionStore.clearSession()

                                return SessionRestorationResult.Failure(
                                    AuthenticationError.INVALID_SESSION,
                                )
                            }

                            if (result.session.userId != identity.userId) {
                                sessionStore.clearSession()

                                return SessionRestorationResult.Failure(
                                    AuthenticationError.TENANT_ACCESS_DENIED,
                                )
                            }

                            persistSession(result.session)

                            SessionRestorationResult.Success(result.session)
                        }
                    }
                }
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            SessionRestorationResult.Failure(
                AuthenticationError.UNKNOWN_ERROR,
            )
        }
    }

    override suspend fun signIn(
        email: String,
        password: String,
    ): AuthenticationResult {
        return try {
            when (
                val identityResult =
                    identityProvider.signIn(
                        email,
                        password,
                    )
            ) {
                is IdentityProviderResult.Failure -> {
                    AuthenticationResult.Failure(
                        identityResult.error.toAuthenticationError(),
                    )
                }

                is IdentityProviderResult.Success -> {
                    when (
                        val backendResult =
                            authenticationBackend.authenticate(
                                identityResult.idToken,
                            )
                    ) {
                        is BackendAuthenticationResult.Failure -> {
                            AuthenticationResult.Failure(
                                backendResult.error,
                            )
                        }

                        is BackendAuthenticationResult.Success -> {
                            if (!isValidSession(backendResult.session)) {
                                sessionStore.clearSession()

                                return AuthenticationResult.Failure(
                                    AuthenticationError.INVALID_SESSION,
                                )
                            }

                            if (backendResult.session.userId != identityResult.userId) {
                                sessionStore.clearSession()

                                return AuthenticationResult.Failure(
                                    AuthenticationError.TENANT_ACCESS_DENIED,
                                )
                            }

                            persistSession(backendResult.session)

                            AuthenticationResult.Success(backendResult.session)
                        }
                    }
                }
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            AuthenticationResult.Failure(
                AuthenticationError.UNKNOWN_ERROR,
            )
        }
    }

    override suspend fun selectTenant(tenantId: String): AuthenticationResult {
        return try {
            val identity =
                identityProvider.observeIdentity().first()
                    ?: return AuthenticationResult.Failure(
                        AuthenticationError.SESSION_EXPIRED,
                    )

            when (val tokenResult = identityProvider.getIdToken()) {
                is IdentityProviderResult.Failure -> {
                    AuthenticationResult.Failure(
                        tokenResult.error.toAuthenticationError(),
                    )
                }

                is IdentityProviderResult.Success -> {
                    if (tokenResult.userId != identity.userId) {
                        return AuthenticationResult.Failure(
                            AuthenticationError.TENANT_ACCESS_DENIED,
                        )
                    }

                    when (
                        val result =
                            authenticationBackend.selectTenant(
                                idToken = tokenResult.idToken,
                                tenantId = tenantId,
                            )
                    ) {
                        is BackendAuthenticationResult.Failure -> {
                            AuthenticationResult.Failure(
                                result.error,
                            )
                        }

                        is BackendAuthenticationResult.Success -> {
                            if (!isValidSession(result.session)) {
                                sessionStore.clearSession()

                                return AuthenticationResult.Failure(
                                    AuthenticationError.INVALID_SESSION,
                                )
                            }

                            if (
                                result.session.userId != identity.userId ||
                                result.session.tenantId != tenantId
                            ) {
                                return AuthenticationResult.Failure(
                                    AuthenticationError.TENANT_ACCESS_DENIED,
                                )
                            }

                            persistSession(result.session)

                            AuthenticationResult.Success(result.session)
                        }
                    }
                }
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            AuthenticationResult.Failure(
                AuthenticationError.UNKNOWN_ERROR,
            )
        }
    }


    override suspend fun signOut(): AuthenticationOperationResult {
        var providerFailure = false

        try {
            identityProvider.signOut()
        } catch (exception: CancellationException) {
            sessionStore.clearSession()
            throw exception
        } catch (exception: Exception) {
            providerFailure = true
        }

        return try {
            sessionStore.clearSession()

            if (providerFailure) {
                AuthenticationOperationResult.Failure(
                    AuthenticationError.UNKNOWN_ERROR,
                )
            } else {
                AuthenticationOperationResult.Success
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            AuthenticationOperationResult.Failure(
                AuthenticationError.UNKNOWN_ERROR,
            )
        }
    }

    override fun observeSession(): Flow<UserSession?> = sessionStore.observeSession().map { it?.session }

    private fun isValidSession(session: UserSession): Boolean =
        UserSessionValidator.validate(session) is UserSessionValidationResult.Valid

    private suspend fun persistSession(session: UserSession) {
        sessionStore.saveSession(
            PersistedAuthenticationSession(
                session = session,
                lastValidatedAt = clock.now(),
            ),
        )
    }

    private suspend fun offlineOrFailure(cachedSession: PersistedAuthenticationSession?): SessionRestorationResult {
        if (cachedSession == null) {
            return SessionRestorationResult.Failure(
                AuthenticationError.NETWORK_ERROR,
            )
        }
        if (!isValidSession(cachedSession.session)) {
            sessionStore.clearSession()

            return SessionRestorationResult.Failure(
                AuthenticationError.INVALID_SESSION,
            )
        }

        val now = clock.now()
        val lastValidatedAt = cachedSession.lastValidatedAt

        val timestampIsValid =
            now > 0L &&
                    lastValidatedAt > 0L &&
                    lastValidatedAt <= now

        if (!timestampIsValid) {
            sessionStore.clearSession()

            return SessionRestorationResult.Failure(
                AuthenticationError.NETWORK_ERROR,
            )
        }

        val sessionAge = now - lastValidatedAt

        if (sessionAge > maxOfflineSessionAgeMillis) {
            sessionStore.clearSession()

            return SessionRestorationResult.Failure(
                AuthenticationError.NETWORK_ERROR,
            )
        }

        return SessionRestorationResult.Offline(
            cachedSession.session,
        )
    }

    private fun IdentityProviderError.toAuthenticationError(): AuthenticationError =
        when (this) {
            IdentityProviderError.INVALID_CREDENTIALS -> {
                AuthenticationError.INVALID_CREDENTIALS
            }

            IdentityProviderError.USER_NOT_FOUND -> {
                AuthenticationError.USER_NOT_FOUND
            }

            IdentityProviderError.ACCOUNT_DISABLED -> {
                AuthenticationError.ACCOUNT_DISABLED
            }

            IdentityProviderError.EMAIL_NOT_VERIFIED -> {
                AuthenticationError.EMAIL_NOT_VERIFIED
            }

            IdentityProviderError.NETWORK_ERROR -> {
                AuthenticationError.NETWORK_ERROR
            }

            IdentityProviderError.TOO_MANY_REQUESTS -> {
                AuthenticationError.TOO_MANY_REQUESTS
            }

            IdentityProviderError.SESSION_EXPIRED -> {
                AuthenticationError.SESSION_EXPIRED
            }

            IdentityProviderError.UNKNOWN_ERROR -> {
                AuthenticationError.UNKNOWN_ERROR
            }
        }
}

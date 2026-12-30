
package com.logmytravel.data.authentication

import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.logmytravel.core.identity.IdentityProviderIdentity
import com.logmytravel.domain.service.IdentityProvider
import com.logmytravel.domain.service.IdentityProviderError
import com.logmytravel.domain.service.IdentityProviderResult
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.auth.code
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implementação multiplataforma do IdentityProvider usando GitLive Firebase.
 *
 * Responsável exclusivamente pela autenticação no provedor externo.
 * A autorização e a sessão do LogMyTravel continuam sob responsabilidade
 * do backend.
 */
class FirebaseIdentityProvider : IdentityProvider {

    private val firebaseAuth = Firebase.auth

    override suspend fun signIn(
        email: String,
        password: String
    ): IdentityProviderResult {
        return try {
            val result = firebaseAuth.signInWithEmailAndPassword(
                email = email.trim(),
                password = password
            )

            val user = result.user
                ?: return IdentityProviderResult.Failure(
                    IdentityProviderError.UNKNOWN_ERROR
                )

            val token = user.getIdToken(forceRefresh = false)
                ?: return IdentityProviderResult.Failure(
                    IdentityProviderError.UNKNOWN_ERROR
                )

            IdentityProviderResult.Success(
                userId = user.uid,
                idToken = token
            )
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Throwable) {
            IdentityProviderResult.Failure(
                mapFirebaseError(exception)
            )
        }
    }

    override suspend fun getIdToken(
        forceRefresh: Boolean
    ): IdentityProviderResult {
        return try {
            val user = firebaseAuth.currentUser
                ?: return IdentityProviderResult.Failure(
                    IdentityProviderError.SESSION_EXPIRED
                )

            val token = user.getIdToken(forceRefresh)
                ?: return IdentityProviderResult.Failure(
                    IdentityProviderError.SESSION_EXPIRED
                )

            IdentityProviderResult.Success(
                userId = user.uid,
                idToken = token
            )
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Throwable) {
            IdentityProviderResult.Failure(
                mapFirebaseError(exception)
            )
        }
    }

    override fun observeIdentity(): Flow<IdentityProviderIdentity?> {
        return firebaseAuth.authStateChanged.map { user ->
            user?.let {
                IdentityProviderIdentity(userId = it.uid)
            }
        }
    }

    override suspend fun signOut() {
        firebaseAuth.signOut()
    }

    /**
     * Traduz erros do Firebase para erros independentes do provedor.
     */
    private fun mapFirebaseError(
        exception: Throwable
    ): IdentityProviderError {
        return when (exception) {
            is FirebaseAuthInvalidCredentialsException ->
                IdentityProviderError.INVALID_CREDENTIALS

            is FirebaseAuthInvalidUserException -> {
                when (exception.code) {
                    "ERROR_USER_DISABLED" ->
                        IdentityProviderError.ACCOUNT_DISABLED

                    "ERROR_USER_NOT_FOUND" ->
                        IdentityProviderError.USER_NOT_FOUND

                    else ->
                        IdentityProviderError.SESSION_EXPIRED
                }
            }

            is FirebaseAuthException -> {
                when (exception.code) {
                    "ERROR_TOO_MANY_REQUESTS" ->
                        IdentityProviderError.TOO_MANY_REQUESTS

                    "ERROR_NETWORK_REQUEST_FAILED" ->
                        IdentityProviderError.NETWORK_ERROR

                    "ERROR_USER_DISABLED" ->
                        IdentityProviderError.ACCOUNT_DISABLED

                    "ERROR_USER_NOT_FOUND" ->
                        IdentityProviderError.USER_NOT_FOUND

                    "ERROR_INVALID_CREDENTIAL",
                    "ERROR_WRONG_PASSWORD",
                    "ERROR_INVALID_EMAIL" ->
                        IdentityProviderError.INVALID_CREDENTIALS

                    else ->
                        IdentityProviderError.UNKNOWN_ERROR
                }
            }

            else -> IdentityProviderError.UNKNOWN_ERROR
        }
    }
}

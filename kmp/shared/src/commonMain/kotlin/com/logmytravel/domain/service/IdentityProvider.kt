
package com.logmytravel.domain.service

import com.logmytravel.core.identity.IdentityProviderIdentity
import kotlinx.coroutines.flow.Flow

/**
 * Abstração independente do provedor de identidade.
 *
 * Implementações concretas poderão utilizar Firebase
 * ou outro serviço de autenticação.
 */
interface IdentityProvider {

    /**
     * Autentica o usuário utilizando e-mail e senha.
     */
    suspend fun signIn(
        email: String,
        password: String
    ): IdentityProviderResult

    /**
     * Obtém um ID Token válido para comunicação
     * autenticada com o backend.
     *
     * forceRefresh permite solicitar renovação do token.
     */
    suspend fun getIdToken(
        forceRefresh: Boolean = false
    ): IdentityProviderResult

    /**
     * Observa alterações na identidade autenticada.
     *
     * null significa que não existe identidade autenticada.
     */
    fun observeIdentity(): Flow<IdentityProviderIdentity?>

    /**
     * Encerra a autenticação no provedor.
     */
    suspend fun signOut()
}

/**
 * Resultado da interação com o provedor de identidade.
 */
sealed interface IdentityProviderResult {

    data class Success(
        val userId: String,
        val idToken: String
    ) : IdentityProviderResult

    data class Failure(
        val error: IdentityProviderError
    ) : IdentityProviderResult
}

/**
 * Erros independentes da tecnologia utilizada.
 */
enum class IdentityProviderError {
    INVALID_CREDENTIALS,
    USER_NOT_FOUND,
    ACCOUNT_DISABLED,
    EMAIL_NOT_VERIFIED,
    NETWORK_ERROR,
    TOO_MANY_REQUESTS,
    SESSION_EXPIRED,
    UNKNOWN_ERROR
}

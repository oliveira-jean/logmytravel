
package com.logmytravel.domain.repository

import com.logmytravel.core.identity.AuthenticationOperationResult
import com.logmytravel.core.identity.AuthenticationResult
import com.logmytravel.core.identity.SessionRestorationResult
import com.logmytravel.core.identity.UserSession
import kotlinx.coroutines.flow.Flow

/**
 * Contrato de autenticação do LogMyTravel.
 *
 * Independente do provedor de identidade.
 */
interface AuthenticationRepository {

    /**
     * Restaura uma sessão existente e solicita
     * nova autorização ao backend.
     */
    suspend fun restoreSession(): SessionRestorationResult

    /**
     * Autentica o usuário e obtém a sessão inicial.
     */
    suspend fun signIn(
        email: String,
        password: String
    ): AuthenticationResult

    /**
     * Encerra a sessão autenticada.
     */
    suspend fun signOut(): AuthenticationOperationResult

    /**
     * Observa alterações da sessão atual.
     *
     * null representa ausência de sessão autorizada.
     */
    fun observeSession(): Flow<UserSession?>

    /**
     * Solicita a troca do tenant ativo.
     *
     * A nova sessão somente deve ser publicada
     * após confirmação da autorização pelo backend.
     */
    suspend fun selectTenant(
        tenantId: String
    ): AuthenticationResult
}

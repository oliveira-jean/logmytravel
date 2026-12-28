
package com.logmytravel.domain.service

import com.logmytravel.core.identity.AuthenticationError
import com.logmytravel.core.identity.UserSession

/**
 * Contrato de comunicação com o backend responsável
 * pela autenticação e autorização dos tenants.
 *
 * O backend valida o ID Token e determina quais
 * permissões e tenants estão disponíveis ao usuário.
 */
interface AuthenticationBackend {

    /**
     * Valida o ID Token e retorna a sessão autorizada.
     */
    suspend fun authenticate(
        idToken: String
    ): BackendAuthenticationResult

    /**
     * Solicita autorização para trocar o tenant ativo.
     *
     * A troca somente será aceita após validação
     * pelo backend.
     */
    suspend fun selectTenant(
        idToken: String,
        tenantId: String
    ): BackendAuthenticationResult
}

/**
 * Resultado tipado da autenticação no backend.
 */
sealed interface BackendAuthenticationResult {

    data class Success(
        val session: UserSession
    ) : BackendAuthenticationResult

    data class Failure(
        val error: AuthenticationError
    ) : BackendAuthenticationResult
}

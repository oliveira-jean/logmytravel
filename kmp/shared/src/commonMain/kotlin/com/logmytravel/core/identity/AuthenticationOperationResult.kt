
package com.logmytravel.core.identity

/**
 * Resultado de operações de autenticação
 * que não precisam retornar uma sessão.
 */
sealed interface AuthenticationOperationResult {

    data object Success : AuthenticationOperationResult

    data class Failure(
        val error: AuthenticationError
    ) : AuthenticationOperationResult
}

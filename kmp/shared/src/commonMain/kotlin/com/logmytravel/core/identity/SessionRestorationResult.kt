
package com.logmytravel.core.identity

/**
 * Resultado da restauração de uma sessão do LogMyTravel.
 */
sealed interface SessionRestorationResult {

    /**
     * Sessão validada e autorizada pelo backend.
     */
    data class Success(
        val session: UserSession
    ) : SessionRestorationResult

    /**
     * Não existe identidade autenticada no provedor.
     *
     * É uma condição normal, não um erro.
     */
    data object NoSession : SessionRestorationResult

    /**
     * Existe uma identidade, mas não foi possível
     * restaurar uma sessão autorizada.
     */
    data class Failure(
        val error: AuthenticationError
    ) : SessionRestorationResult
}

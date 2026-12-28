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
     * Sessão local anteriormente autorizada.
     *
     * Permite continuidade operacional offline,
     * mas não representa autorização remota atual.
     */
    data class Offline(
        val session: UserSession
    ) : SessionRestorationResult

    /**
     * Não existe identidade autenticada no provedor.
     */
    data object NoSession : SessionRestorationResult

    /**
     * Não foi possível restaurar uma sessão utilizável.
     */
    data class Failure(
        val error: AuthenticationError
    ) : SessionRestorationResult
}

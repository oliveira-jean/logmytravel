
package com.logmytravel.core.identity

/**
 * Representa a situação atual da sessão do usuário.
 *
 * Não representa estados transitórios de operações
 * nem mensagens de erro da interface.
 */
sealed interface AuthenticationState {

    /**
     * A aplicação ainda está verificando
     * se existe uma sessão restaurável.
     */
    data object RestoringSession : AuthenticationState

    /**
     * Não existe sessão autenticada.
     */
    data object Unauthenticated : AuthenticationState

    /**
     * Existe uma sessão autenticada.
     */
    data class Authenticated(
        val session: UserSession
    ) : AuthenticationState
}

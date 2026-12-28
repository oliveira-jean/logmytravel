package com.logmytravel.presentation.authentication

import com.logmytravel.core.identity.UserSession

/**
 * Estado de apresentação da autenticação.
 *
 * Uma sessão offline permite continuidade local,
 * mas não representa autorização remota atual.
 */
data class AuthenticationUiState(
    val session: UserSession? = null,
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val error: String? = null
) {

    /**
     * Existe uma sessão disponível para uso local.
     */
    val isAuthenticated: Boolean
        get() = session != null

    /**
     * Não existe sessão e a restauração terminou.
     */
    val isUnauthenticated: Boolean
        get() = session == null && !isLoading

    /**
     * Existe uma sessão, mas sem validação remota atual.
     */
    val isAuthenticatedOffline: Boolean
        get() = session != null && isOffline

    /**
     * Existe uma sessão validada pelo backend.
     */
    val isAuthenticatedOnline: Boolean
        get() = session != null && !isOffline
}

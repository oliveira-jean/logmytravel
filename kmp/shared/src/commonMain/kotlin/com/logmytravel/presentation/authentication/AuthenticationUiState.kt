
package com.logmytravel.presentation.authentication

import com.logmytravel.core.identity.UserSession

/**
 * Estado visual e operacional da autenticação.
 *
 * Mantém a sessão anterior durante operações
 * que não alteram a identidade autenticada.
 */
data class AuthenticationUiState(
    val session: UserSession? = null,
    val isLoading: Boolean = true,
    val error: String? = null
) {
    val isAuthenticated: Boolean
        get() = session != null

    val isUnauthenticated: Boolean
        get() = session == null && !isLoading
}

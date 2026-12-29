
package com.logmytravel.core.identity

/**
 * Resultado de operações de autenticação.
 */
sealed interface AuthenticationResult {

    data class Success(
        val session: UserSession
    ) : AuthenticationResult

    data class Failure(
        val error: AuthenticationError
    ) : AuthenticationResult
}

/**
 * Erros tipados de autenticação.
 */
enum class AuthenticationError {

    INVALID_CREDENTIALS,

    USER_NOT_FOUND,

    ACCOUNT_DISABLED,

    EMAIL_NOT_VERIFIED,

    NETWORK_ERROR,

    SESSION_EXPIRED,

    TENANT_ACCESS_DENIED,

    INVALID_SESSION,

    TOO_MANY_REQUESTS,

    UNKNOWN_ERROR
}


package com.logmytravel.core.identity

/**
 * Resultado da validação estrutural de uma sessão.
 */
sealed interface UserSessionValidationResult {

    data object Valid : UserSessionValidationResult

    data class Invalid(
        val errors: List<UserSessionValidationError>
    ) : UserSessionValidationResult
}

enum class UserSessionValidationError {
    EMPTY_USER_ID,
    EMPTY_TENANT_ID
}

/**
 * Valida a consistência estrutural do contexto de sessão.
 *
 * Não substitui autenticação ou autorização no backend.
 */
object UserSessionValidator {

    fun validate(
        session: UserSession
    ): UserSessionValidationResult {

        val errors = mutableListOf<UserSessionValidationError>()

        if (session.userId.isBlank()) {
            errors.add(UserSessionValidationError.EMPTY_USER_ID)
        }

        if (session.tenantId.isBlank()) {
            errors.add(UserSessionValidationError.EMPTY_TENANT_ID)
        }

        return if (errors.isEmpty()) {
            UserSessionValidationResult.Valid
        } else {
            UserSessionValidationResult.Invalid(errors)
        }
    }
}

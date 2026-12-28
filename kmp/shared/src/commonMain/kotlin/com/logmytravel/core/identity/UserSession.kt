
package com.logmytravel.core.identity

/**
 * Tipo de contexto em que o usuário está operando.
 */
enum class AccountType {
    INDIVIDUAL,
    CORPORATE
}

/**
 * Representa o contexto de uma sessão autenticada.
 *
 * Não contém tokens nem credenciais.
 * Os dados devem ser fornecidos por uma camada
 * de autenticação confiável.
 */
data class UserSession(
    val userId: String,
    val tenantId: String,
    val accountType: AccountType
)

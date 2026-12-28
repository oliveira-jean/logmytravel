
package com.logmytravel.core.identity

/**
 * Identidade autenticada no provedor externo.
 *
 * Não contém tokens ou credenciais.
 * Não representa uma sessão autorizada no LogMyTravel.
 */
data class IdentityProviderIdentity(
    val userId: String
)

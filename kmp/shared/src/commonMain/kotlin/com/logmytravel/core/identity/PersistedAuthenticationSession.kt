
package com.logmytravel.core.identity

/**
 * Representa uma sessão autorizada anteriormente
 * pelo backend e persistida localmente.
 *
 * A existência deste registro não significa que
 * a autorização continua válida no servidor.
 */
data class PersistedAuthenticationSession(
    val session: UserSession,
    val lastValidatedAt: Long
)

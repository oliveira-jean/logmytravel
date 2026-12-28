
package com.logmytravel.domain.repository

import com.logmytravel.core.identity.PersistedAuthenticationSession
import kotlinx.coroutines.flow.Flow

/**
 * Persistência local da sessão autorizada.
 *
 * Não armazena senhas nem tokens de identidade.
 */
interface AuthenticationSessionStore {

    /**
     * Observa a última sessão autorizada armazenada.
     */
    fun observeSession(): Flow<PersistedAuthenticationSession?>

    /**
     * Persiste uma sessão autorizada e sua data
     * de última validação pelo backend.
     */
    suspend fun saveSession(
        session: PersistedAuthenticationSession
    )

    /**
     * Remove a sessão armazenada.
     */
    suspend fun clearSession()
}

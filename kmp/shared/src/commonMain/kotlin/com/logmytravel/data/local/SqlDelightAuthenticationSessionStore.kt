
package com.logmytravel.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.logmytravel.core.identity.AccountType
import com.logmytravel.core.identity.PersistedAuthenticationSession
import com.logmytravel.core.identity.UserSession
import com.logmytravel.database.LogMyTravelDatabase
import com.logmytravel.domain.repository.AuthenticationSessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

/**
 * Implementação multiplataforma do armazenamento de sessão
 * utilizando SQLDelight.
 *
 * Persiste somente o contexto da sessão previamente validada.
 * Tokens de autenticação não são armazenados neste repositório.
 */
class SqlDelightAuthenticationSessionStore(
    private val database: LogMyTravelDatabase,
    private val queryDispatcher: kotlinx.coroutines.CoroutineDispatcher =
        Dispatchers.Default
) : AuthenticationSessionStore {

    private val queries = database.authenticationSessionQueries

    override fun observeSession(): Flow<PersistedAuthenticationSession?> {
        return queries.selectSession { userId, tenantId, accountType, lastValidatedAt ->
            PersistedAuthenticationSession(
                session = UserSession(
                    userId = userId,
                    tenantId = tenantId,
                    accountType = AccountType.valueOf(accountType)
                ),
                lastValidatedAt = lastValidatedAt
            )
        }
            .asFlow()
            .mapToOneOrNull(queryDispatcher)
    }

    override suspend fun saveSession(
        session: PersistedAuthenticationSession
    ) {
        require(session.lastValidatedAt > 0L) {
            "lastValidatedAt must be a positive Unix timestamp."
        }

        require(session.session.userId.isNotBlank()) {
            "userId must not be blank."
        }

        require(session.session.tenantId.isNotBlank()) {
            "tenantId must not be blank."
        }

        queries.upsertSession(
            user_id = session.session.userId,
            tenant_id = session.session.tenantId,
            account_type = session.session.accountType.name,
            last_validated_at = session.lastValidatedAt
        )
    }

    override suspend fun clearSession() {
        queries.clearSession()
    }
}

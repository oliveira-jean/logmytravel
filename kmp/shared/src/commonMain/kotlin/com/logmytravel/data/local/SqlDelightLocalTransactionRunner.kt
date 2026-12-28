
package com.logmytravel.data.local

import com.logmytravel.database.LogMyTravelDatabase
import com.logmytravel.domain.repository.LocalTransactionRunner

/**
 * Implementação de LocalTransactionRunner utilizando SQLDelight.
 *
 * Garante commit ou rollback das operações locais executadas
 * dentro do bloco de transação.
 */
class SqlDelightLocalTransactionRunner(
    private val database: LogMyTravelDatabase
) : LocalTransactionRunner {

    override fun <T> transaction(
        block: () -> T
    ): T {
        var result: T? = null

        database.transaction {
            result = block()
        }

        @Suppress("UNCHECKED_CAST")
        return result as T
    }
}

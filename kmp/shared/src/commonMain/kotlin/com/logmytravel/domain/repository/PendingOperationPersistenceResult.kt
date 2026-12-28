
package com.logmytravel.domain.repository

/**
 * Resultado das operações de persistência do Outbox.
 */
sealed interface PendingOperationPersistenceResult {

    /**
     * Operação de persistência concluída.
     */
    data object Success : PendingOperationPersistenceResult

    /**
     * Operação não encontrada no tenant informado.
     */
    data object NotFound : PendingOperationPersistenceResult

    /**
     * Estado atual diferente do esperado.
     *
     * Protege contra atualizações concorrentes ou desatualizadas.
     */
    data object StateConflict : PendingOperationPersistenceResult

    /**
     * Falha de persistência identificada por código.
     */
    data class Failure(
        val error: PendingOperationPersistenceError
    ) : PendingOperationPersistenceResult
}

/**
 * Códigos de erros de persistência do Outbox.
 */
enum class PendingOperationPersistenceError {

    DUPLICATE_ID,

    CONSTRAINT_VIOLATION,

    DATABASE_ERROR
}

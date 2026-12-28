
package com.logmytravel.domain.model

/**
 * Resultado de uma transição no ciclo de vida da Outbox.
 */
sealed interface PendingOperationLifecycleResult {

    data class Success(
        val operation: PendingOperation
    ) : PendingOperationLifecycleResult

    data class Failure(
        val error: PendingOperationLifecycleError
    ) : PendingOperationLifecycleResult
}

/**
 * Erros possíveis nas transições de estado.
 */
enum class PendingOperationLifecycleError {
    INVALID_OPERATION_DATA,
    OPERATION_ALREADY_PROCESSING,
    OPERATION_NOT_PROCESSING,
    OPERATION_ALREADY_ACKNOWLEDGED,
    OPERATION_NOT_RETRYABLE,
    INVALID_TIMESTAMP,
    TIMESTAMP_BEFORE_CREATION,
    TIMESTAMP_BEFORE_LAST_ATTEMPT
}

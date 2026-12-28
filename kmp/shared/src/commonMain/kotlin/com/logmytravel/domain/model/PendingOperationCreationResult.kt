
package com.logmytravel.domain.model

/**
 * Resultado da criação de uma operação pendente.
 */
sealed interface PendingOperationCreationResult {

    data class Success(
        val operation: PendingOperation
    ) : PendingOperationCreationResult

    data class Failure(
        val errors: List<PendingOperationValidationError>
    ) : PendingOperationCreationResult
}

/**
 * Erros possíveis na validação da operação.
 */

enum class PendingOperationValidationError {
    INVALID_OPERATION_ID,
    INVALID_TENANT_ID,
    INVALID_AGGREGATE_ID,
    EMPTY_PAYLOAD,
    INVALID_CREATED_AT,
    INVALID_RETRY_COUNT,
    INVALID_LAST_ATTEMPT_AT,
    INVALID_STATUS,
    EMPTY_LAST_ERROR,

    PROCESSING_WITHOUT_ATTEMPT,
    PROCESSING_WITHOUT_RETRY_COUNT,
    PROCESSING_WITH_ERROR,

    FAILED_WITHOUT_ATTEMPT,
    FAILED_WITHOUT_RETRY_COUNT,
    FAILED_WITHOUT_ERROR,

    ACKNOWLEDGED_WITHOUT_ATTEMPT,
    ACKNOWLEDGED_WITHOUT_RETRY_COUNT,
    ACKNOWLEDGED_WITH_ERROR,

    PENDING_WITH_ERROR,
    LAST_ATTEMPT_BEFORE_CREATION
}

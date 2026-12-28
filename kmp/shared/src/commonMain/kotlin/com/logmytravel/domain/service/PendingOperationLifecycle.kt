
package com.logmytravel.domain.service

import com.logmytravel.domain.factory.PendingOperationFactory
import com.logmytravel.domain.model.OperationStatus
import com.logmytravel.domain.model.PendingOperation
import com.logmytravel.domain.model.PendingOperationCreationResult
import com.logmytravel.domain.model.PendingOperationLifecycleError
import com.logmytravel.domain.model.PendingOperationLifecycleResult

/**
 * Gerencia as transições de estado de uma operação da Outbox.
 *
 * Serviço puro: não acessa banco, rede ou relógio do sistema.
 */
object PendingOperationLifecycle {

    /**
     * Inicia o processamento de uma operação pendente.
     */
    fun startProcessing(
        operation: PendingOperation,
        timestamp: Long
    ): PendingOperationLifecycleResult {

        val validation = validate(operation)
        if (validation != null) {
            return failure(validation)
        }

        if (operation.status == OperationStatus.ACKNOWLEDGED) {
            return failure(
                PendingOperationLifecycleError.OPERATION_ALREADY_ACKNOWLEDGED
            )
        }

        if (operation.status == OperationStatus.PROCESSING) {
            return failure(
                PendingOperationLifecycleError.OPERATION_ALREADY_PROCESSING
            )
        }

        if (timestamp <= 0L) {
            return failure(
                PendingOperationLifecycleError.INVALID_TIMESTAMP
            )
        }

        if (timestamp < operation.createdAt) {
            return failure(
                PendingOperationLifecycleError.TIMESTAMP_BEFORE_CREATION
            )
        }

        if (
            operation.lastAttemptAt != null &&
            timestamp < operation.lastAttemptAt
        ) {
            return failure(
                PendingOperationLifecycleError.TIMESTAMP_BEFORE_LAST_ATTEMPT
            )
        }

        return success(
            operation.copy(
                status = OperationStatus.PROCESSING,
                lastAttemptAt = timestamp,
                retryCount = operation.retryCount + 1,
                lastError = null
            )
        )
    }

    /**
     * Confirma que o servidor aceitou e processou a operação.
     */
    fun acknowledge(
        operation: PendingOperation,
        timestamp: Long
    ): PendingOperationLifecycleResult {

        val validation = validate(operation)
        if (validation != null) {
            return failure(validation)
        }

        if (operation.status == OperationStatus.ACKNOWLEDGED) {
            return failure(
                PendingOperationLifecycleError.OPERATION_ALREADY_ACKNOWLEDGED
            )
        }

        if (operation.status != OperationStatus.PROCESSING) {
            return failure(
                PendingOperationLifecycleError.OPERATION_NOT_PROCESSING
            )
        }

        val timestampError = validateTransitionTimestamp(
            operation = operation,
            timestamp = timestamp
        )

        if (timestampError != null) {
            return failure(timestampError)
        }

        return success(
            operation.copy(
                status = OperationStatus.ACKNOWLEDGED
            )
        )
    }

    /**
     * Registra uma falha durante o processamento.
     */
    fun fail(
        operation: PendingOperation,
        timestamp: Long,
        errorMessage: String
    ): PendingOperationLifecycleResult {

        val validation = validate(operation)
        if (validation != null) {
            return failure(validation)
        }

        if (operation.status != OperationStatus.PROCESSING) {
            return failure(
                PendingOperationLifecycleError.OPERATION_NOT_PROCESSING
            )
        }

        val timestampError = validateTransitionTimestamp(
            operation = operation,
            timestamp = timestamp
        )

        if (timestampError != null) {
            return failure(timestampError)
        }

        if (errorMessage.isBlank()) {
            return failure(
                PendingOperationLifecycleError.INVALID_OPERATION_DATA
            )
        }

        return success(
            operation.copy(
                status = OperationStatus.FAILED,
                lastError = errorMessage.trim()
            )
        )
    }

    /**
     * Retorna uma operação com falha para a fila de pendências.
     *
     * A política de backoff e elegibilidade será implementada
     * posteriormente no mecanismo de sincronização.
     */
    fun retry(
        operation: PendingOperation
    ): PendingOperationLifecycleResult {

        val validation = validate(operation)
        if (validation != null) {
            return failure(validation)
        }

        if (operation.status == OperationStatus.ACKNOWLEDGED) {
            return failure(
                PendingOperationLifecycleError.OPERATION_ALREADY_ACKNOWLEDGED
            )
        }

        if (operation.status != OperationStatus.FAILED) {
            return failure(
                PendingOperationLifecycleError.OPERATION_NOT_RETRYABLE
            )
        }

        return success(
            operation.copy(
                status = OperationStatus.PENDING,
                lastError = null
            )
        )
    }

    /**
     * Valida os dados estruturais da operação.
     */
    private fun validate(
        operation: PendingOperation
    ): PendingOperationLifecycleError? {

        return when (
            PendingOperationFactory.create(
                operationId = operation.operationId,
                tenantId = operation.tenantId,
                aggregateType = operation.aggregateType,
                aggregateId = operation.aggregateId,
                operationType = operation.operationType,
                payload = operation.payload,
                createdAt = operation.createdAt,
                status = operation.status,
                retryCount = operation.retryCount,
                lastAttemptAt = operation.lastAttemptAt,
                lastError = operation.lastError
            )
        ) {
            is PendingOperationCreationResult.Success -> null

            is PendingOperationCreationResult.Failure ->
                PendingOperationLifecycleError.INVALID_OPERATION_DATA
        }
    }

    private fun validateTransitionTimestamp(
        operation: PendingOperation,
        timestamp: Long
    ): PendingOperationLifecycleError? {

        if (timestamp <= 0L) {
            return PendingOperationLifecycleError.INVALID_TIMESTAMP
        }

        if (timestamp < operation.createdAt) {
            return PendingOperationLifecycleError.TIMESTAMP_BEFORE_CREATION
        }

        if (
            operation.lastAttemptAt != null &&
            timestamp < operation.lastAttemptAt
        ) {
            return PendingOperationLifecycleError.TIMESTAMP_BEFORE_LAST_ATTEMPT
        }

        return null
    }

    private fun success(
        operation: PendingOperation
    ) = PendingOperationLifecycleResult.Success(operation)

    private fun failure(
        error: PendingOperationLifecycleError
    ) = PendingOperationLifecycleResult.Failure(error)
}

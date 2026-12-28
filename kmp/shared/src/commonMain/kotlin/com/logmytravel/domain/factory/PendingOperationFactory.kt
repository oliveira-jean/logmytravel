
package com.logmytravel.domain.factory

import com.logmytravel.domain.model.PendingOperation
import com.logmytravel.domain.model.PendingOperationCreationResult
import com.logmytravel.domain.model.PendingOperationValidationError
import com.logmytravel.domain.model.OperationStatus
import com.logmytravel.domain.model.AggregateType
import com.logmytravel.domain.model.OperationType

object PendingOperationFactory {

    private val uuidRegex = Regex(
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[1-8][0-9a-fA-F]{3}-[89aAbB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}$"
    )

    fun create(
        operationId: String,
        tenantId: String,
        aggregateType: AggregateType,
        aggregateId: String,
        operationType: OperationType,
        payload: String,
        createdAt: Long,
        status: OperationStatus = OperationStatus.PENDING,
        retryCount: Int = 0,
        lastAttemptAt: Long? = null,
        lastError: String? = null
    ): PendingOperationCreationResult {

        val errors = mutableListOf<PendingOperationValidationError>()

        if (!uuidRegex.matches(operationId.trim())) {
            errors.add(PendingOperationValidationError.INVALID_OPERATION_ID)
        }

        if (!uuidRegex.matches(tenantId.trim())) {
            errors.add(PendingOperationValidationError.INVALID_TENANT_ID)
        }

        if (!uuidRegex.matches(aggregateId.trim())) {
            errors.add(PendingOperationValidationError.INVALID_AGGREGATE_ID)
        }

        if (payload.isBlank()) {
            errors.add(PendingOperationValidationError.EMPTY_PAYLOAD)
        }

        if (createdAt <= 0L) {
            errors.add(PendingOperationValidationError.INVALID_CREATED_AT)
        }

        if (retryCount < 0) {
            errors.add(PendingOperationValidationError.INVALID_RETRY_COUNT)
        }

        if (lastAttemptAt != null && lastAttemptAt <= 0L) {
            errors.add(PendingOperationValidationError.INVALID_LAST_ATTEMPT_AT)
        }

        if (
    lastAttemptAt != null &&
    lastAttemptAt > 0 &&
    lastAttemptAt < createdAt
) {
    errors += PendingOperationValidationError.LAST_ATTEMPT_BEFORE_CREATION
}

        if (lastError != null && lastError.isBlank()) {
            errors.add(PendingOperationValidationError.EMPTY_LAST_ERROR)
        }


        // Valida invariantes específicas de cada estado.
        when (status) {

            OperationStatus.PENDING -> {
    if (!lastError.isNullOrBlank()) {
        errors.add(
            PendingOperationValidationError.PENDING_WITH_ERROR
        )
    }
}

            OperationStatus.PROCESSING -> {
                if (lastAttemptAt == null) {
                    errors.add(
                        PendingOperationValidationError.PROCESSING_WITHOUT_ATTEMPT
                    )
                }

                if (retryCount < 1) {
                    errors.add(
                        PendingOperationValidationError.PROCESSING_WITHOUT_RETRY_COUNT
                    )
                }

                if (lastError != null) {
                    errors.add(
                        PendingOperationValidationError.PROCESSING_WITH_ERROR
                    )
                }
            }

            OperationStatus.FAILED -> {
                if (lastAttemptAt == null) {
                    errors.add(
                        PendingOperationValidationError.FAILED_WITHOUT_ATTEMPT
                    )
                }

                if (retryCount < 1) {
                    errors.add(
                        PendingOperationValidationError.FAILED_WITHOUT_RETRY_COUNT
                    )
                }

                if (lastError.isNullOrBlank()) {
                    errors.add(
                        PendingOperationValidationError.FAILED_WITHOUT_ERROR
                    )
                }
            }

            OperationStatus.ACKNOWLEDGED -> {
                if (lastAttemptAt == null) {
                    errors.add(
                        PendingOperationValidationError.ACKNOWLEDGED_WITHOUT_ATTEMPT
                    )
                }

                if (retryCount < 1) {
                    errors.add(
                        PendingOperationValidationError.ACKNOWLEDGED_WITHOUT_RETRY_COUNT
                    )
                }

                if (lastError != null) {
                    errors.add(
                        PendingOperationValidationError.ACKNOWLEDGED_WITH_ERROR
                    )
                }
            }
        }


        if (errors.isNotEmpty()) {
            return PendingOperationCreationResult.Failure(errors)
        }

        return PendingOperationCreationResult.Success(
            PendingOperation(
                operationId = operationId.trim().lowercase(),
                tenantId = tenantId.trim().lowercase(),
                aggregateType = aggregateType,
                aggregateId = aggregateId.trim().lowercase(),
                operationType = operationType,
                payload = payload.trim(),
                createdAt = createdAt,
                status = status,
                retryCount = retryCount,
                lastAttemptAt = lastAttemptAt,
                lastError = lastError?.trim()
            )
        )
    }
}

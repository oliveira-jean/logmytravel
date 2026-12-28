
package com.logmytravel.data.local

import com.logmytravel.database.Pending_operation
import com.logmytravel.domain.model.AggregateType
import com.logmytravel.domain.model.OperationStatus
import com.logmytravel.domain.model.OperationType
import com.logmytravel.domain.model.PendingOperation

/**
 * Conversões entre o registro SQLDelight e o modelo de domínio.
 *
 * O domínio não depende dos tipos gerados pelo banco.
 */
internal object PendingOperationLocalMapper {

    fun toDomain(
        operation: Pending_operation
    ): PendingOperation {
        return PendingOperation(
            operationId = operation.operation_id,
            tenantId = operation.tenant_id,
            aggregateType = AggregateType.valueOf(
                operation.aggregate_type
            ),
            aggregateId = operation.aggregate_id,
            operationType = OperationType.valueOf(
                operation.operation_type
            ),
            payload = operation.payload,
            createdAt = operation.created_at,
            status = OperationStatus.valueOf(
                operation.status
            ),
            retryCount = operation.retry_count.toInt(),
            lastAttemptAt = operation.last_attempt_at,
            lastError = operation.last_error
        )
    }
}

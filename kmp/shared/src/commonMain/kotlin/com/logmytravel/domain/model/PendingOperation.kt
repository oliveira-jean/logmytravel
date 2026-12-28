
package com.logmytravel.domain.model

/**
 * Representa uma operação local aguardando sincronização
 * com o servidor.
 */
data class PendingOperation(
    val operationId: String,
    val tenantId: String,
    val aggregateType: AggregateType,
    val aggregateId: String,
    val operationType: OperationType,
    val payload: String,
    val createdAt: Long,
    val status: OperationStatus,
    val retryCount: Int = 0,
    val lastAttemptAt: Long? = null,
    val lastError: String? = null
)

/**
 * Tipo da entidade afetada pela operação.
 */
enum class AggregateType {
    VEHICLE,
    TRIP,
    STOP
}

/**
 * Operação que deverá ser executada no servidor.
 */
enum class OperationType {
    CREATE,
    UPDATE,
    DELETE
}

/**
 * Estado de sincronização da operação.
 */
enum class OperationStatus {
    PENDING,
    PROCESSING,
    FAILED,
    ACKNOWLEDGED
}

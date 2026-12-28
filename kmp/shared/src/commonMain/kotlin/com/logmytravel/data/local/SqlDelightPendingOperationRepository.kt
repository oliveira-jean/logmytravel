
package com.logmytravel.data.local

import com.logmytravel.database.LogMyTravelDatabase
import com.logmytravel.domain.model.OperationStatus
import com.logmytravel.domain.model.PendingOperation
import com.logmytravel.domain.repository.PendingOperationPersistenceError
import com.logmytravel.domain.repository.PendingOperationPersistenceResult
import com.logmytravel.domain.repository.PendingOperationRepository
import kotlinx.coroutines.CancellationException

/**
 * Implementação multiplataforma do PendingOperationRepository.
 *
 * Utiliza SQLDelight sem dependência de APIs específicas de plataforma.
 */
class SqlDelightPendingOperationRepository(
    private val database: LogMyTravelDatabase
) : PendingOperationRepository {

    private val queries = database.pendingOperationQueries

    override suspend fun insert(
        operation: PendingOperation
    ): PendingOperationPersistenceResult {
        return try {
            queries.insertOperation(
                operation_id = operation.operationId,
                tenant_id = operation.tenantId,
                aggregate_type = operation.aggregateType.name,
                aggregate_id = operation.aggregateId,
                operation_type = operation.operationType.name,
                payload = operation.payload,
                created_at = operation.createdAt,
                status = operation.status.name,
                retry_count = operation.retryCount.toLong(),
                last_attempt_at = operation.lastAttemptAt,
                last_error = operation.lastError
            )

            PendingOperationPersistenceResult.Success

        } catch (exception: CancellationException) {
            throw exception

        } catch (exception: Exception) {
            PendingOperationPersistenceResult.Failure(
                PendingOperationPersistenceError.DATABASE_ERROR
            )
        }
    }

    override suspend fun findById(
        operationId: String,
        tenantId: String
    ): PendingOperation? {
        return queries.selectOperationById(
            operation_id = operationId,
            tenant_id = tenantId
        ).executeAsOneOrNull()?.let(
            PendingOperationLocalMapper::toDomain
        )
    }

    override suspend fun findPendingByTenant(
        tenantId: String,
        limit: Long
    ): List<PendingOperation> {
        require(limit > 0L) {
            "Limit must be greater than zero."
        }

        return queries.selectPendingOperations(
    tenant_id = tenantId,
    value_ = limit
).executeAsList().map(
            PendingOperationLocalMapper::toDomain
        )
    }

    override suspend fun updateState(
        operation: PendingOperation,
        expectedStatus: OperationStatus
    ): PendingOperationPersistenceResult {
        return try {
            val affectedRows = queries.updateOperationState(
    status = operation.status.name,
    retry_count = operation.retryCount.toLong(),
    last_attempt_at = operation.lastAttemptAt,
    last_error = operation.lastError,
    operation_id = operation.operationId,
    tenant_id = operation.tenantId,
    status_ = expectedStatus.name
).value

            when {
                affectedRows > 0L ->
                    PendingOperationPersistenceResult.Success

                findById(
                    operation.operationId,
                    operation.tenantId
                ) == null ->
                    PendingOperationPersistenceResult.NotFound

                else ->
                    PendingOperationPersistenceResult.StateConflict
            }

        } catch (exception: CancellationException) {
            throw exception

        } catch (exception: Exception) {
            PendingOperationPersistenceResult.Failure(
                PendingOperationPersistenceError.DATABASE_ERROR
            )
        }
    }

    override suspend fun deleteAcknowledged(
        operationId: String,
        tenantId: String
    ): PendingOperationPersistenceResult {
        return try {
            val affectedRows = queries.deleteAcknowledgedOperation(
                operation_id = operationId,
                tenant_id = tenantId
            ).value

            if (affectedRows > 0L) {
                PendingOperationPersistenceResult.Success
            } else {
                PendingOperationPersistenceResult.NotFound
            }

        } catch (exception: CancellationException) {
            throw exception

        } catch (exception: Exception) {
            PendingOperationPersistenceResult.Failure(
                PendingOperationPersistenceError.DATABASE_ERROR
            )
        }
    }
}

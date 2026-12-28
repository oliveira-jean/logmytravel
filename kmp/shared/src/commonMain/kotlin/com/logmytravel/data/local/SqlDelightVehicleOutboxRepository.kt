package com.logmytravel.data.local

import com.logmytravel.database.LogMyTravelDatabase
import com.logmytravel.domain.model.AggregateType
import com.logmytravel.domain.model.OperationType
import com.logmytravel.domain.model.PendingOperation
import com.logmytravel.domain.model.Vehicle
import com.logmytravel.domain.repository.VehicleOutboxPersistenceError
import com.logmytravel.domain.repository.VehicleOutboxPersistenceResult
import com.logmytravel.domain.repository.VehicleOutboxRepository
import kotlinx.coroutines.CancellationException

/**
 * Persiste veículo e operação Outbox na mesma transação SQLite.
 *
 * Garante a consistência entre o agregado e sua operação de sincronização.
 */
class SqlDelightVehicleOutboxRepository(
    private val database: LogMyTravelDatabase
) : VehicleOutboxRepository {

    override suspend fun insertVehicleWithOperation(
        vehicle: Vehicle,
        operation: PendingOperation
    ): VehicleOutboxPersistenceResult {

        // Valida a consistência entre veículo e operação Outbox.
        if (
            vehicle.tenantId != operation.tenantId ||
            vehicle.id != operation.aggregateId ||
            operation.aggregateType != AggregateType.VEHICLE ||
            operation.operationType != OperationType.CREATE
        ) {
            return VehicleOutboxPersistenceResult.Failure(
                VehicleOutboxPersistenceError.CONSTRAINT_VIOLATION
            )
        }

        return try {
            database.transaction {

                // Primeiro persiste o veículo.
                database.vehicleQueries.insertVehicle(
                    id = vehicle.id,
                    tenant_id = vehicle.tenantId,
                    model = vehicle.model,
                    plate = vehicle.plate,
                    created_at = vehicle.createdAt,
                    updated_at = vehicle.updatedAt
                )

                // Depois registra a operação correspondente no Outbox.
                database.pendingOperationQueries.insertOperation(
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
            }

            VehicleOutboxPersistenceResult.Success

        } catch (exception: CancellationException) {
            throw exception

        } catch (exception: Exception) {
            VehicleOutboxPersistenceResult.Failure(
                VehicleOutboxPersistenceError.DATABASE_ERROR
            )
        }
    }
}

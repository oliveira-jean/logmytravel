
package com.logmytravel.domain.repository

import com.logmytravel.domain.model.PendingOperation
import com.logmytravel.domain.model.Vehicle

/**
 * Contrato para persistência atômica de veículo e operação Outbox.
 *
 * As duas entidades devem ser gravadas na mesma transação local.
 */
interface VehicleOutboxRepository {

    suspend fun insertVehicleWithOperation(
        vehicle: Vehicle,
        operation: PendingOperation
    ): VehicleOutboxPersistenceResult
}

/**
 * Resultado da persistência conjunta.
 */
sealed interface VehicleOutboxPersistenceResult {

    data object Success : VehicleOutboxPersistenceResult

    data class Failure(
        val error: VehicleOutboxPersistenceError
    ) : VehicleOutboxPersistenceResult
}

enum class VehicleOutboxPersistenceError {
    DUPLICATE_VEHICLE_ID,
    DUPLICATE_OPERATION_ID,
    CONSTRAINT_VIOLATION,
    DATABASE_ERROR
}

package com.logmytravel.domain.usecase

import com.logmytravel.core.result.VehicleValidationError
import com.logmytravel.domain.model.PendingOperationValidationError
import com.logmytravel.domain.model.Vehicle
import com.logmytravel.domain.repository.VehicleOutboxPersistenceError

sealed interface CreateVehicleResult {

    data class Success(
        val vehicle: Vehicle
    ) : CreateVehicleResult

    data class ValidationFailure(
        val errors: List<VehicleValidationError>
    ) : CreateVehicleResult

    data class OperationValidationFailure(
        val errors: List<PendingOperationValidationError>
    ) : CreateVehicleResult

    data class PersistenceFailure(
        val error: VehicleOutboxPersistenceError
    ) : CreateVehicleResult
}

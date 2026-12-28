
package com.logmytravel.core.result

import com.logmytravel.domain.model.Vehicle

/**
 * Resultado da tentativa de criação de um veículo.
 */
sealed interface VehicleCreationResult {

    data class Success(
        val vehicle: Vehicle
    ) : VehicleCreationResult

    data class Failure(
        val errors: List<VehicleValidationError>
    ) : VehicleCreationResult
}

/**
 * Erros possíveis na validação de um veículo.
 */
enum class VehicleValidationError {
    INVALID_ID,
    INVALID_TENANT_ID,
    EMPTY_MODEL,
    INVALID_PLATE,
    INVALID_CREATED_AT,
    INVALID_UPDATED_AT
}


package com.logmytravel.core.result

import com.logmytravel.domain.model.Trip

/**
 * Resultado da tentativa de criação de uma viagem.
 */
sealed interface TripCreationResult {

    data class Success(
        val trip: Trip
    ) : TripCreationResult

    data class Failure(
        val errors: List<TripValidationError>
    ) : TripCreationResult
}

/**
 * Erros possíveis na validação de uma viagem.
 */
enum class TripValidationError {
    INVALID_ID,
    INVALID_TENANT_ID,
    INVALID_DRIVER_ID,
    INVALID_VEHICLE_ID,

    EMPTY_ORIGIN,
    EMPTY_DESTINATION,
    INVALID_ORIGIN_COORDINATES,
    INVALID_DESTINATION_COORDINATES,

    INVALID_PLANNED_START_AT,
    INVALID_STARTED_AT,
    INVALID_START_ODOMETER,

    INVALID_ENDED_AT,
    INVALID_END_ODOMETER,

    EMPTY_CANCELLATION_REASON,
    INVALID_CANCELLED_AT,
    INVALID_CANCELLATION_ODOMETER,

    INVALID_STATUS,
    INVALID_CREATED_AT,
    INVALID_UPDATED_AT
}

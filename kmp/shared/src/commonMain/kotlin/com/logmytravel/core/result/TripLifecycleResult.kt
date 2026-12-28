
package com.logmytravel.core.result

import com.logmytravel.domain.model.Trip

/**
 * Resultado de uma operação do ciclo de vida de uma viagem.
 */
sealed interface TripLifecycleResult {

    data class Success(
        val trip: Trip
    ) : TripLifecycleResult

    data class Failure(
        val error: TripLifecycleError
    ) : TripLifecycleResult
}

/**
 * Erros possíveis durante as transições de estado.
 */
enum class TripLifecycleError {

    // Invalid state transitions
    TRIP_ALREADY_STARTED,
    TRIP_NOT_STARTED,
    TRIP_ALREADY_COMPLETED,
    TRIP_ALREADY_CANCELLED,
    INVALID_TRIP_DATA,

    // Invalid operation data
    INVALID_TIMESTAMP,
    INVALID_START_ODOMETER,
    INVALID_END_ODOMETER,
    INVALID_CANCELLATION_ODOMETER,

    // Cancellation
    EMPTY_CANCELLATION_REASON,

    // Chronological inconsistencies
    TIMESTAMP_BEFORE_CREATION,
    TIMESTAMP_BEFORE_START
}

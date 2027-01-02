
package com.logmytravel.core.result

import com.logmytravel.domain.model.Stop

/**
 * Resultado de uma operação de gerenciamento das paradas.
 */
sealed interface TripStopManagerResult {

    data class Success(
        val stops: List<Stop>
    ) : TripStopManagerResult

    data class Failure(
        val error: TripStopManagerError
    ) : TripStopManagerResult
}

/**
 * Erros possíveis no gerenciamento das paradas.
 */
enum class TripStopManagerError {

    // Integridade dos dados
    INVALID_TRIP,
    INVALID_STOP,
    STOP_NOT_FOUND,
    DUPLICATE_STOP_ID,
    DUPLICATE_SEQUENCE,
    STOP_BELONGS_TO_ANOTHER_TRIP,
    CREATED_AT_IMMUTABLE,
    INVALID_UPDATED_AT,

    // Estado da viagem
    TRIP_NOT_EDITABLE,
    STOP_ALREADY_VISITED,

    // Operações
    INVALID_SEQUENCE,
    INVALID_STOP_ORDER
}

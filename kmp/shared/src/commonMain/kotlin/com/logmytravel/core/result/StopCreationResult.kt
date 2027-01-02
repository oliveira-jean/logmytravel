
package com.logmytravel.core.result

import com.logmytravel.domain.model.Stop

/**
 * Resultado da tentativa de criação de uma parada.
 */
sealed interface StopCreationResult {

    data class Success(
        val stop: Stop
    ) : StopCreationResult

    data class Failure(
        val errors: List<StopValidationError>
    ) : StopCreationResult
}

/**
 * Erros possíveis na validação de uma parada.
 */
enum class StopValidationError {
    INVALID_ID,
    INVALID_TRIP_ID,

    EMPTY_LOCATION,
    INVALID_COORDINATES,

    INVALID_SEQUENCE,

    INVALID_ARRIVAL_TIME,
    INVALID_DEPARTURE_TIME,
    DEPARTURE_BEFORE_ARRIVAL,

    INVALID_CREATED_AT,
    INVALID_UPDATED_AT,

    // RN-06 — Integridade do ciclo operacional
    DEPARTURE_WITHOUT_ARRIVAL,

    // RN-07 e RN-08 — Integridade cronológica
    ARRIVAL_BEFORE_CREATION,
    DEPARTURE_BEFORE_CREATION,

    // RN-09 — Integridade da última atualização
    UPDATED_AT_BEFORE_ARRIVAL,
    UPDATED_AT_BEFORE_DEPARTURE
}


package com.logmytravel.core.result

import com.logmytravel.domain.model.StopEvent

/**
 * Resultado da criação e validação de um evento de parada.
 */
sealed interface StopEventCreationResult {

    data class Success(
        val event: StopEvent
    ) : StopEventCreationResult

    data class Failure(
        val errors: List<StopEventValidationError>
    ) : StopEventCreationResult
}

/**
 * Erros possíveis na validação de um evento.
 */
enum class StopEventValidationError {

    INVALID_EVENT_ID,
    INVALID_TRIP_ID,
    INVALID_STOP_ID,

    INVALID_EVENT_TYPE,

    INVALID_OCCURRED_AT,
    INVALID_RECORDED_AT,

}

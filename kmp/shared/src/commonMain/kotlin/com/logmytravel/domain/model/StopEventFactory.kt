
package com.logmytravel.domain.model

import com.logmytravel.core.result.StopEventCreationResult
import com.logmytravel.core.result.StopEventValidationError

/**
 * Valida e normaliza eventos operacionais de paradas.
 *
 * Não realiza persistência nem sincronização.
 */
object StopEventFactory {

    private val uuidRegex = Regex(
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-" +
        "[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
    )

    fun create(event: StopEvent): StopEventCreationResult {

        val errors = mutableListOf<StopEventValidationError>()

        if (!uuidRegex.matches(event.eventId)) {
            errors.add(StopEventValidationError.INVALID_EVENT_ID)
        }

        if (!uuidRegex.matches(event.tripId)) {
            errors.add(StopEventValidationError.INVALID_TRIP_ID)
        }

        if (!uuidRegex.matches(event.stopId)) {
            errors.add(StopEventValidationError.INVALID_STOP_ID)
        }

        if (event.occurredAt <= 0) {
            errors.add(StopEventValidationError.INVALID_OCCURRED_AT)
        }

        if (event.recordedAt <= 0) {
            errors.add(StopEventValidationError.INVALID_RECORDED_AT)
        }

        if (errors.isNotEmpty()) {
            return StopEventCreationResult.Failure(errors.distinct())
        }

        val normalizedEvent = event.copy(
            eventId = event.eventId.lowercase(),
            tripId = event.tripId.lowercase(),
            stopId = event.stopId.lowercase()
        )

        return StopEventCreationResult.Success(normalizedEvent)
    }
}

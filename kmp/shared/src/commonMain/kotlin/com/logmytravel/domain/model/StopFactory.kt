
package com.logmytravel.domain.model

import com.logmytravel.core.result.StopCreationResult
import com.logmytravel.core.result.StopValidationError

/**
 * Responsável por validar e normalizar uma parada.
 *
 * Regras de integridade que dependem da viagem ou de outras
 * paradas serão tratadas posteriormente pelo TripStopManager.
 */
object StopFactory {

    private val uuidRegex = Regex(
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-" +
        "[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
    )

    fun create(stop: Stop): StopCreationResult {
        val errors = mutableListOf<StopValidationError>()

        if (!uuidRegex.matches(stop.id)) {
            errors.add(StopValidationError.INVALID_ID)
        }

        if (!uuidRegex.matches(stop.tripId)) {
            errors.add(StopValidationError.INVALID_TRIP_ID)
        }

        val normalizedLocation = normalizeLocation(stop.location)

        if (normalizedLocation.description.isBlank()) {
            errors.add(StopValidationError.EMPTY_LOCATION)
        }

        if (!hasValidCoordinates(normalizedLocation)) {
            errors.add(StopValidationError.INVALID_COORDINATES)
        }

        if (stop.sequence <= 0) {
            errors.add(StopValidationError.INVALID_SEQUENCE)
        }

        if (stop.arrivedAt != null && stop.arrivedAt <= 0) {
            errors.add(StopValidationError.INVALID_ARRIVAL_TIME)
        }

        if (stop.departedAt != null && stop.departedAt <= 0) {
            errors.add(StopValidationError.INVALID_DEPARTURE_TIME)
        }

       // Só compara os horários quando ambos são válidos.
if (
    stop.arrivedAt != null &&
    stop.departedAt != null &&
    stop.arrivedAt > 0 &&
    stop.departedAt > 0 &&
    stop.departedAt < stop.arrivedAt
) {
    errors.add(StopValidationError.DEPARTURE_BEFORE_ARRIVAL)
}

        if (stop.createdAt <= 0) {
            errors.add(StopValidationError.INVALID_CREATED_AT)
        }

        if (stop.updatedAt < stop.createdAt) {
            errors.add(StopValidationError.INVALID_UPDATED_AT)
        }

        // -----------------------------------------------------
        // INTEGRIDADE TEMPORAL — RN-06 a RN-09
        // -----------------------------------------------------

        val arrivedAt = stop.arrivedAt
        val departedAt = stop.departedAt
        val createdAt = stop.createdAt
        val updatedAt = stop.updatedAt

        // RN-06 — Não permite saída sem chegada registrada.
        if (departedAt != null &&
            departedAt > 0L &&
            arrivedAt == null
        ) {
            errors.add(
                StopValidationError.DEPARTURE_WITHOUT_ARRIVAL
            )
        }

        // RN-07 — A chegada não pode anteceder a criação.
        if (arrivedAt != null &&
            arrivedAt > 0L &&
            createdAt > 0L &&
            arrivedAt < createdAt
        ) {
            errors.add(
                StopValidationError.ARRIVAL_BEFORE_CREATION
            )
        }

        // RN-08 — A saída não pode anteceder a criação.
        if (departedAt != null &&
            departedAt > 0L &&
            createdAt > 0L &&
            departedAt < createdAt
        ) {
            errors.add(
                StopValidationError.DEPARTURE_BEFORE_CREATION
            )
        }

        // RN-09 — A atualização não pode anteceder a chegada.
        if (arrivedAt != null &&
            arrivedAt > 0L &&
            updatedAt > 0L &&
            updatedAt < arrivedAt
        ) {
            errors.add(
                StopValidationError.UPDATED_AT_BEFORE_ARRIVAL
            )
        }

        // RN-09 — A atualização não pode anteceder a saída.
        if (departedAt != null &&
            departedAt > 0L &&
            updatedAt > 0L &&
            updatedAt < departedAt
        ) {
            errors.add(
                StopValidationError.UPDATED_AT_BEFORE_DEPARTURE
            )
        }

        if (errors.isNotEmpty()) {
            return StopCreationResult.Failure(errors.distinct())
        }

        val normalizedStop = stop.copy(
            id = stop.id.lowercase(),
            tripId = stop.tripId.lowercase(),
            location = normalizedLocation
        )

        return StopCreationResult.Success(normalizedStop)
    }

    private fun normalizeLocation(location: Location): Location {
        return location.copy(
            description = location.description.trim(),
            city = location.city?.trim()?.takeIf { it.isNotEmpty() },
            state = location.state?.trim()?.takeIf { it.isNotEmpty() }
        )
    }

    private fun hasValidCoordinates(location: Location): Boolean {
        val latitude = location.latitude
        val longitude = location.longitude

        if (latitude == null && longitude == null) return true
        if (latitude == null || longitude == null) return false

        return latitude in -90.0..90.0 &&
               longitude in -180.0..180.0
    }
}


package com.logmytravel.domain.model

import com.logmytravel.core.result.TripCreationResult
import com.logmytravel.core.result.TripValidationError
import com.logmytravel.domain.validation.TripDomainValidator

/**
 * Responsible for validating and creating Trip entities.
 *
 * Delegates domain integrity rules to TripDomainValidator.
 * Normalizes identifiers and location data before returning
 * a successfully created Trip.
 */
object TripFactory {

    private val uuidRegex = Regex(
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
    )

    fun create(trip: Trip): TripCreationResult {

        val errors = mutableListOf<TripValidationError>()

        // -------------------------------------------------
        // Identifiers
        // -------------------------------------------------

        if (!isValidUuid(trip.id)) {
            errors.add(TripValidationError.INVALID_ID)
        }

        if (!isValidUuid(trip.tenantId)) {
            errors.add(TripValidationError.INVALID_TENANT_ID)
        }

        if (!isValidUuid(trip.driverId)) {
            errors.add(TripValidationError.INVALID_DRIVER_ID)
        }

        if (!isValidUuid(trip.vehicleId)) {
            errors.add(TripValidationError.INVALID_VEHICLE_ID)
        }

        // -------------------------------------------------
        // Normalize route data
        // -------------------------------------------------

        val normalizedTrip = trip.copy(
            id = trip.id.lowercase(),
            tenantId = trip.tenantId.lowercase(),
            driverId = trip.driverId.lowercase(),
            vehicleId = trip.vehicleId.lowercase(),
            origin = normalizeLocation(trip.origin),
            destination = normalizeLocation(trip.destination),
            cancellationReason = trip.cancellationReason
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        )

        // -------------------------------------------------
        // Route validation
        // -------------------------------------------------

        if (normalizedTrip.origin.description.isBlank()) {
            errors.add(TripValidationError.EMPTY_ORIGIN)
        }

        if (normalizedTrip.destination.description.isBlank()) {
            errors.add(TripValidationError.EMPTY_DESTINATION)
        }

        if (!hasValidCoordinates(normalizedTrip.origin)) {
            errors.add(TripValidationError.INVALID_ORIGIN_COORDINATES)
        }

        if (!hasValidCoordinates(normalizedTrip.destination)) {
            errors.add(TripValidationError.INVALID_DESTINATION_COORDINATES)
        }

        // -------------------------------------------------
        // Centralized domain validation
        // -------------------------------------------------

        errors.addAll(
            TripDomainValidator.validate(normalizedTrip)
        )

        // -------------------------------------------------
        // Result
        // -------------------------------------------------

        return if (errors.isEmpty()) {
            TripCreationResult.Success(normalizedTrip)
        } else {
            TripCreationResult.Failure(errors.distinct())
        }
    }

    private fun isValidUuid(value: String): Boolean {
        return uuidRegex.matches(value)
    }

    private fun hasValidCoordinates(location: Location): Boolean {

        val latitude = location.latitude
        val longitude = location.longitude

        if (latitude == null && longitude == null) {
            return true
        }

        if (latitude == null || longitude == null) {
            return false
        }

        return latitude in -90.0..90.0 &&
            longitude in -180.0..180.0
    }

    private fun normalizeLocation(location: Location): Location {
        return location.copy(
            description = location.description.trim(),
            city = location.city
                ?.trim()
                ?.takeIf { it.isNotEmpty() },
            state = location.state
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        )
    }
}

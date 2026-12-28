
package com.logmytravel.domain.model

import com.logmytravel.core.result.TripLifecycleError
import com.logmytravel.core.result.TripLifecycleResult
import com.logmytravel.domain.validation.TripDomainValidator

/**
 * Controls valid state transitions of a Trip.
 *
 * Validates the current entity before executing operations
 * and validates the resulting entity before returning it.
 */
object TripLifecycle {

    /**
     * Starts a planned trip.
     */
    fun start(
        trip: Trip,
        timestamp: Long,
        startOdometer: Long
    ): TripLifecycleResult {

        // Check lifecycle state first.
        when (trip.status) {
            TripStatus.IN_PROGRESS ->
                return failure(TripLifecycleError.TRIP_ALREADY_STARTED)

            TripStatus.COMPLETED ->
                return failure(TripLifecycleError.TRIP_ALREADY_COMPLETED)

            TripStatus.CANCELLED ->
                return failure(TripLifecycleError.TRIP_ALREADY_CANCELLED)

            TripStatus.DRAFT -> Unit
        }

        // Validate existing entity.
        if (TripDomainValidator.validate(trip).isNotEmpty()) {
            return failure(TripLifecycleError.INVALID_TRIP_DATA)
        }

        if (timestamp <= 0 || timestamp < trip.updatedAt) {
            return failure(TripLifecycleError.INVALID_TIMESTAMP)
        }

        if (timestamp < trip.createdAt) {
            return failure(TripLifecycleError.TIMESTAMP_BEFORE_CREATION)
        }

        if (startOdometer < 0) {
            return failure(TripLifecycleError.INVALID_START_ODOMETER)
        }

        val updatedTrip = trip.copy(
            startedAt = timestamp,
            startOdometer = startOdometer,
            status = TripStatus.IN_PROGRESS,
            updatedAt = timestamp
        )

        return successIfValid(updatedTrip)
    }

    /**
     * Completes an ongoing trip.
     */
    fun complete(
        trip: Trip,
        timestamp: Long,
        endOdometer: Long
    ): TripLifecycleResult {

        when (trip.status) {
            TripStatus.DRAFT ->
                return failure(TripLifecycleError.TRIP_NOT_STARTED)

            TripStatus.COMPLETED ->
                return failure(TripLifecycleError.TRIP_ALREADY_COMPLETED)

            TripStatus.CANCELLED ->
                return failure(TripLifecycleError.TRIP_ALREADY_CANCELLED)

            TripStatus.IN_PROGRESS -> Unit
        }

        if (TripDomainValidator.validate(trip).isNotEmpty()) {
            return failure(TripLifecycleError.INVALID_TRIP_DATA)
        }

        if (timestamp <= 0) {
    return failure(TripLifecycleError.INVALID_TIMESTAMP)
}

val startedAt = trip.startedAt
    ?: return failure(TripLifecycleError.INVALID_TRIP_DATA)

val startOdometer = trip.startOdometer
    ?: return failure(TripLifecycleError.INVALID_TRIP_DATA)

// Specific chronological validation comes first.
if (timestamp < startedAt) {
    return failure(TripLifecycleError.TIMESTAMP_BEFORE_START)
}

// Prevent operations from moving the record backwards.
if (timestamp < trip.updatedAt) {
    return failure(TripLifecycleError.INVALID_TIMESTAMP)
}

        if (endOdometer < startOdometer) {
            return failure(TripLifecycleError.INVALID_END_ODOMETER)
        }

        if (endOdometer < 0) {
            return failure(TripLifecycleError.INVALID_END_ODOMETER)
        }

        val updatedTrip = trip.copy(
            endedAt = timestamp,
            endOdometer = endOdometer,
            status = TripStatus.COMPLETED,
            updatedAt = timestamp
        )

        return successIfValid(updatedTrip)
    }

    /**
     * Cancels a planned or ongoing trip.
     *
     * An ongoing trip requires the odometer reading
     * at the moment of cancellation.
     */
    fun cancel(
        trip: Trip,
        timestamp: Long,
        reason: String,
        cancellationOdometer: Long? = null
    ): TripLifecycleResult {

        when (trip.status) {
            TripStatus.COMPLETED ->
                return failure(TripLifecycleError.TRIP_ALREADY_COMPLETED)

            TripStatus.CANCELLED ->
                return failure(TripLifecycleError.TRIP_ALREADY_CANCELLED)

            TripStatus.DRAFT,
            TripStatus.IN_PROGRESS -> Unit
        }

        if (TripDomainValidator.validate(trip).isNotEmpty()) {
            return failure(TripLifecycleError.INVALID_TRIP_DATA)
        }

        if (timestamp <= 0 || timestamp < trip.updatedAt) {
            return failure(TripLifecycleError.INVALID_TIMESTAMP)
        }

        if (timestamp < trip.createdAt) {
            return failure(TripLifecycleError.TIMESTAMP_BEFORE_CREATION)
        }

        if (reason.isBlank()) {
            return failure(TripLifecycleError.EMPTY_CANCELLATION_REASON)
        }

        if (trip.status == TripStatus.IN_PROGRESS) {

            val startedAt = trip.startedAt
                ?: return failure(TripLifecycleError.INVALID_TRIP_DATA)

            val startOdometer = trip.startOdometer
                ?: return failure(TripLifecycleError.INVALID_TRIP_DATA)

            if (timestamp < startedAt) {
                return failure(TripLifecycleError.TIMESTAMP_BEFORE_START)
            }

            if (cancellationOdometer == null ||
                cancellationOdometer < startOdometer
            ) {
                return failure(
                    TripLifecycleError.INVALID_CANCELLATION_ODOMETER
                )
            }

        } else if (cancellationOdometer != null) {

            return failure(
                TripLifecycleError.INVALID_CANCELLATION_ODOMETER
            )
        }

        val updatedTrip = trip.copy(
            cancellationReason = reason.trim(),
            cancelledAt = timestamp,
            cancellationOdometer = cancellationOdometer,
            status = TripStatus.CANCELLED,
            updatedAt = timestamp
        )

        return successIfValid(updatedTrip)
    }

    /**
     * Validates the resulting entity before returning success.
     */
    private fun successIfValid(trip: Trip): TripLifecycleResult {

        if (TripDomainValidator.validate(trip).isNotEmpty()) {
            return failure(TripLifecycleError.INVALID_TRIP_DATA)
        }

        return TripLifecycleResult.Success(trip)
    }

    private fun failure(
        error: TripLifecycleError
    ): TripLifecycleResult {
        return TripLifecycleResult.Failure(error)
    }
}


package com.logmytravel.domain.validation

import com.logmytravel.core.result.TripValidationError
import com.logmytravel.domain.model.Trip
import com.logmytravel.domain.model.TripStatus

/**
 * Centralizes Trip domain integrity rules.
 *
 * Returns typed validation errors shared by all platforms.
 */
object TripDomainValidator {

    fun validate(trip: Trip): List<TripValidationError> {

        val errors = mutableListOf<TripValidationError>()

        // General timestamps
        if (trip.createdAt <= 0) {
            errors.add(TripValidationError.INVALID_CREATED_AT)
        }

        if (trip.updatedAt < trip.createdAt) {
            errors.add(TripValidationError.INVALID_UPDATED_AT)
        }

        // Planned start
        if (trip.plannedStartAt != null &&
            trip.plannedStartAt <= 0
        ) {
            errors.add(TripValidationError.INVALID_PLANNED_START_AT)
        }

        // Actual start
        if (trip.startedAt != null) {

            if (trip.startedAt <= 0 ||
                trip.startedAt < trip.createdAt
            ) {
                errors.add(TripValidationError.INVALID_STARTED_AT)
            }
        }

        if (trip.startOdometer != null &&
            trip.startOdometer < 0
        ) {
            errors.add(TripValidationError.INVALID_START_ODOMETER)
        }

        // Completion
        if (trip.endedAt != null) {

            if (trip.endedAt <= 0 ||
                trip.startedAt == null ||
                trip.endedAt < trip.startedAt
            ) {
                errors.add(TripValidationError.INVALID_ENDED_AT)
            }
        }

        if (trip.endOdometer != null) {

            if (trip.endOdometer < 0 ||
                trip.startOdometer == null ||
                trip.endOdometer < trip.startOdometer
            ) {
                errors.add(TripValidationError.INVALID_END_ODOMETER)
            }
        }

        // Cancellation
        if (trip.cancellationReason != null &&
            trip.cancellationReason.isBlank()
        ) {
            errors.add(TripValidationError.EMPTY_CANCELLATION_REASON)
        }

        if (trip.cancelledAt != null) {

            if (trip.cancelledAt <= 0 ||
                trip.cancelledAt < trip.createdAt ||
                (trip.startedAt != null &&
                 trip.cancelledAt < trip.startedAt)
            ) {
                errors.add(TripValidationError.INVALID_CANCELLED_AT)
            }
        }

        if (trip.cancellationOdometer != null) {

            if (trip.cancellationOdometer < 0 ||
                trip.startOdometer == null ||
                trip.cancellationOdometer < trip.startOdometer
            ) {
                errors.add(
                    TripValidationError.INVALID_CANCELLATION_ODOMETER
                )
            }
        }

        // State consistency
        when (trip.status) {

            TripStatus.DRAFT -> {
                if (trip.startedAt != null ||
                    trip.startOdometer != null ||
                    trip.endedAt != null ||
                    trip.endOdometer != null ||
                    trip.cancelledAt != null ||
                    trip.cancellationReason != null ||
                    trip.cancellationOdometer != null
                ) {
                    errors.add(TripValidationError.INVALID_STATUS)
                }
            }

            TripStatus.IN_PROGRESS -> {
                if (trip.startedAt == null ||
                    trip.startOdometer == null ||
                    trip.endedAt != null ||
                    trip.endOdometer != null ||
                    trip.cancelledAt != null ||
                    trip.cancellationReason != null ||
                    trip.cancellationOdometer != null
                ) {
                    errors.add(TripValidationError.INVALID_STATUS)
                }
            }

            TripStatus.COMPLETED -> {
                if (trip.startedAt == null ||
                    trip.startOdometer == null ||
                    trip.endedAt == null ||
                    trip.endOdometer == null ||
                    trip.cancelledAt != null ||
                    trip.cancellationReason != null ||
                    trip.cancellationOdometer != null
                ) {
                    errors.add(TripValidationError.INVALID_STATUS)
                }
            }

            TripStatus.CANCELLED -> {
                if (trip.cancelledAt == null ||
                    trip.cancellationReason.isNullOrBlank()
                ) {
                    errors.add(TripValidationError.INVALID_STATUS)
                }

                if (trip.startedAt != null) {
                    if (trip.startOdometer == null ||
                        trip.cancellationOdometer == null
                    ) {
                        errors.add(TripValidationError.INVALID_STATUS)
                    }
                } else {
                    if (trip.startOdometer != null ||
                        trip.cancellationOdometer != null
                    ) {
                        errors.add(TripValidationError.INVALID_STATUS)
                    }
                }

                if (trip.endedAt != null ||
                    trip.endOdometer != null
                ) {
                    errors.add(TripValidationError.INVALID_STATUS)
                }
            }
        }

        return errors.distinct()
    }
}

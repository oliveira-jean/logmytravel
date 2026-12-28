
package com.logmytravel.domain.model

import com.logmytravel.core.result.TripLifecycleError
import com.logmytravel.core.result.TripLifecycleResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class TripLifecycleTest {

    private val baseTrip = Trip(
        id = "11111111-1111-1111-1111-111111111111",
        tenantId = "22222222-2222-2222-2222-222222222222",
        driverId = "33333333-3333-3333-3333-333333333333",
        vehicleId = "44444444-4444-4444-4444-444444444444",
        origin = Location("Fortaleza"),
        destination = Location("Sobral"),
        status = TripStatus.DRAFT,
        createdAt = 1_000L,
        updatedAt = 1_000L
    )

    private fun startedTrip(): Trip {
        val result = TripLifecycle.start(
            trip = baseTrip,
            timestamp = 2_000L,
            startOdometer = 10_000L
        )

        return assertIs<TripLifecycleResult.Success>(result).trip
    }

    // -----------------------------------------------------
    // START
    // -----------------------------------------------------

    @Test
    fun shouldStartDraftTrip() {
        val result = TripLifecycle.start(
            baseTrip,
            timestamp = 2_000L,
            startOdometer = 10_000L
        )

        val trip = assertIs<TripLifecycleResult.Success>(result).trip

        assertEquals(TripStatus.IN_PROGRESS, trip.status)
        assertEquals(2_000L, trip.startedAt)
        assertEquals(10_000L, trip.startOdometer)
        assertEquals(2_000L, trip.updatedAt)
    }

    @Test
    fun shouldRejectStartingAlreadyStartedTrip() {
        val result = TripLifecycle.start(
            startedTrip(),
            timestamp = 3_000L,
            startOdometer = 10_100L
        )

        assertEquals(
            TripLifecycleError.TRIP_ALREADY_STARTED,
            assertIs<TripLifecycleResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectNegativeStartOdometer() {
        val result = TripLifecycle.start(
            baseTrip,
            timestamp = 2_000L,
            startOdometer = -1L
        )

        assertEquals(
            TripLifecycleError.INVALID_START_ODOMETER,
            assertIs<TripLifecycleResult.Failure>(result).error
        )
    }

    // -----------------------------------------------------
    // COMPLETE
    // -----------------------------------------------------

    @Test
    fun shouldCompleteStartedTrip() {
        val result = TripLifecycle.complete(
            startedTrip(),
            timestamp = 3_000L,
            endOdometer = 10_150L
        )

        val trip = assertIs<TripLifecycleResult.Success>(result).trip

        assertEquals(TripStatus.COMPLETED, trip.status)
        assertEquals(3_000L, trip.endedAt)
        assertEquals(10_150L, trip.endOdometer)
        assertEquals(3_000L, trip.updatedAt)
    }

    @Test
    fun shouldRejectCompletingDraftTrip() {
        val result = TripLifecycle.complete(
            baseTrip,
            timestamp = 2_000L,
            endOdometer = 10_150L
        )

        assertEquals(
            TripLifecycleError.TRIP_NOT_STARTED,
            assertIs<TripLifecycleResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectEndOdometerLowerThanStart() {
        val result = TripLifecycle.complete(
            startedTrip(),
            timestamp = 3_000L,
            endOdometer = 9_999L
        )

        assertEquals(
            TripLifecycleError.INVALID_END_ODOMETER,
            assertIs<TripLifecycleResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectCompletionBeforeStart() {
        val result = TripLifecycle.complete(
            startedTrip(),
            timestamp = 1_500L,
            endOdometer = 10_150L
        )

        assertEquals(
            TripLifecycleError.TIMESTAMP_BEFORE_START,
            assertIs<TripLifecycleResult.Failure>(result).error
        )
    }

    // -----------------------------------------------------
    // CANCEL
    // -----------------------------------------------------

    @Test
    fun shouldCancelDraftTrip() {
        val result = TripLifecycle.cancel(
            trip = baseTrip,
            timestamp = 2_000L,
            reason = "Viagem não será mais necessária"
        )

        val trip = assertIs<TripLifecycleResult.Success>(result).trip

        assertEquals(TripStatus.CANCELLED, trip.status)
        assertEquals("Viagem não será mais necessária", trip.cancellationReason)
        assertEquals(2_000L, trip.cancelledAt)
        assertEquals(null, trip.cancellationOdometer)
    }

    @Test
    fun shouldCancelStartedTrip() {
        val result = TripLifecycle.cancel(
            trip = startedTrip(),
            timestamp = 3_000L,
            reason = "Problema mecânico",
            cancellationOdometer = 10_075L
        )

        val trip = assertIs<TripLifecycleResult.Success>(result).trip

        assertEquals(TripStatus.CANCELLED, trip.status)
        assertEquals(10_075L, trip.cancellationOdometer)
    }

    @Test
    fun shouldRejectCancellationWithoutReason() {
        val result = TripLifecycle.cancel(
            trip = baseTrip,
            timestamp = 2_000L,
            reason = " "
        )

        assertEquals(
            TripLifecycleError.EMPTY_CANCELLATION_REASON,
            assertIs<TripLifecycleResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectCancellationWithoutOdometerWhenStarted() {
        val result = TripLifecycle.cancel(
            trip = startedTrip(),
            timestamp = 3_000L,
            reason = "Problema mecânico"
        )

        assertEquals(
            TripLifecycleError.INVALID_CANCELLATION_ODOMETER,
            assertIs<TripLifecycleResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectCancellationAfterCompletion() {
        val completedTrip = assertIs<TripLifecycleResult.Success>(
            TripLifecycle.complete(
                startedTrip(),
                timestamp = 3_000L,
                endOdometer = 10_150L
            )
        ).trip

        val result = TripLifecycle.cancel(
            completedTrip,
            timestamp = 4_000L,
            reason = "Cancelamento indevido"
        )

        assertEquals(
            TripLifecycleError.TRIP_ALREADY_COMPLETED,
            assertIs<TripLifecycleResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectStartingCancelledTrip() {
        val cancelledTrip = assertIs<TripLifecycleResult.Success>(
            TripLifecycle.cancel(
                baseTrip,
                timestamp = 2_000L,
                reason = "Cancelada"
            )
        ).trip

        val result = TripLifecycle.start(
            cancelledTrip,
            timestamp = 3_000L,
            startOdometer = 10_000L
        )

        assertEquals(
            TripLifecycleError.TRIP_ALREADY_CANCELLED,
            assertIs<TripLifecycleResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectCancellationOdometerLowerThanStart() {
        val result = TripLifecycle.cancel(
            trip = startedTrip(),
            timestamp = 3_000L,
            reason = "Interrupção",
            cancellationOdometer = 9_999L
        )

        assertEquals(
            TripLifecycleError.INVALID_CANCELLATION_ODOMETER,
            assertIs<TripLifecycleResult.Failure>(result).error
        )
    }


    // -----------------------------------------------------
    // DOMAIN INTEGRITY
    // -----------------------------------------------------

    @Test
    fun shouldRejectStartingTripWithInvalidUpdatedAt() {
        val invalidTrip = baseTrip.copy(
            updatedAt = 500L
        )

        val result = TripLifecycle.start(
            trip = invalidTrip,
            timestamp = 2_000L,
            startOdometer = 10_000L
        )

        assertEquals(
            TripLifecycleError.INVALID_TRIP_DATA,
            assertIs<TripLifecycleResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectCompletingTripWithoutStartOdometer() {
        val invalidTrip = baseTrip.copy(
            startedAt = 2_000L,
            startOdometer = null,
            status = TripStatus.IN_PROGRESS
        )

        val result = TripLifecycle.complete(
            trip = invalidTrip,
            timestamp = 3_000L,
            endOdometer = 10_150L
        )

        assertEquals(
            TripLifecycleError.INVALID_TRIP_DATA,
            assertIs<TripLifecycleResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectCancellingTripWithoutStartTimestamp() {
        val invalidTrip = baseTrip.copy(
            startOdometer = 10_000L,
            status = TripStatus.IN_PROGRESS
        )

        val result = TripLifecycle.cancel(
            trip = invalidTrip,
            timestamp = 3_000L,
            reason = "Problema mecânico",
            cancellationOdometer = 10_075L
        )

        assertEquals(
            TripLifecycleError.INVALID_TRIP_DATA,
            assertIs<TripLifecycleResult.Failure>(result).error
        )
    }

    // -----------------------------------------------------
    // IMMUTABILITY
    // -----------------------------------------------------

    @Test
    fun shouldPreserveOriginalTripAfterStarting() {
        val originalTrip = baseTrip

        val result = TripLifecycle.start(
            trip = originalTrip,
            timestamp = 2_000L,
            startOdometer = 10_000L
        )

        val updatedTrip =
            assertIs<TripLifecycleResult.Success>(result).trip

        // Original entity must remain unchanged.
        assertEquals(TripStatus.DRAFT, originalTrip.status)
        assertEquals(null, originalTrip.startedAt)
        assertEquals(null, originalTrip.startOdometer)

        // Result must contain the new state.
        assertEquals(TripStatus.IN_PROGRESS, updatedTrip.status)
        assertEquals(2_000L, updatedTrip.startedAt)
        assertEquals(10_000L, updatedTrip.startOdometer)
    }


}

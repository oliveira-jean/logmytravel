
package com.logmytravel.domain.model

import com.logmytravel.core.result.TripCreationResult
import com.logmytravel.core.result.TripValidationError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class TripFactoryTest {

    private val origin = Location(
        description = "Fortaleza",
        city = "Fortaleza",
        state = "CE"
    )

    private val destination = Location(
        description = "Sobral",
        city = "Sobral",
        state = "CE"
    )

    private val baseTrip = Trip(
        id = "11111111-1111-1111-1111-111111111111",
        tenantId = "22222222-2222-2222-2222-222222222222",
        driverId = "33333333-3333-3333-3333-333333333333",
        vehicleId = "44444444-4444-4444-4444-444444444444",
        origin = origin,
        destination = destination,
        status = TripStatus.DRAFT,
        createdAt = 1_000L,
        updatedAt = 1_000L
    )

    @Test
    fun shouldCreateValidDraftTrip() {
        val result = TripFactory.create(baseTrip)

        assertIs<TripCreationResult.Success>(result)
        assertEquals(TripStatus.DRAFT, result.trip.status)
    }

    @Test
    fun shouldCreateValidInProgressTrip() {
        val trip = baseTrip.copy(
            startedAt = 2_000L,
            startOdometer = 10_000L,
            status = TripStatus.IN_PROGRESS
        )

        val result = TripFactory.create(trip)

        assertIs<TripCreationResult.Success>(result)
    }

    @Test
    fun shouldCreateValidCompletedTrip() {
        val trip = baseTrip.copy(
            startedAt = 2_000L,
            startOdometer = 10_000L,
            endedAt = 3_000L,
            endOdometer = 10_150L,
            status = TripStatus.COMPLETED
        )

        val result = TripFactory.create(trip)

        assertIs<TripCreationResult.Success>(result)
    }

    @Test
    fun shouldCreateValidCancelledDraftTrip() {
        val trip = baseTrip.copy(
            cancellationReason = "Viagem não será mais necessária",
            cancelledAt = 2_000L,
            status = TripStatus.CANCELLED
        )

        val result = TripFactory.create(trip)

        assertIs<TripCreationResult.Success>(result)
    }

    @Test
    fun shouldCreateValidCancelledInProgressTrip() {
        val trip = baseTrip.copy(
            startedAt = 2_000L,
            startOdometer = 10_000L,
            cancellationReason = "Problema mecânico",
            cancelledAt = 3_000L,
            cancellationOdometer = 10_075L,
            status = TripStatus.CANCELLED
        )

        val result = TripFactory.create(trip)

        assertIs<TripCreationResult.Success>(result)
    }

    @Test
    fun shouldRejectInvalidTripId() {
        val trip = baseTrip.copy(id = "invalid-id")

        val result = TripFactory.create(trip)

        assertIs<TripCreationResult.Failure>(result)
        assertEquals(
            true,
            TripValidationError.INVALID_ID in result.errors
        )
    }

    @Test
    fun shouldRejectEmptyOrigin() {
        val trip = baseTrip.copy(
            origin = origin.copy(description = " ")
        )

        val result = TripFactory.create(trip)

        assertIs<TripCreationResult.Failure>(result)
        assertEquals(
            true,
            TripValidationError.EMPTY_ORIGIN in result.errors
        )
    }

    @Test
    fun shouldRejectInvalidCoordinates() {
        val trip = baseTrip.copy(
            origin = origin.copy(
                latitude = 95.0,
                longitude = -38.0
            )
        )

        val result = TripFactory.create(trip)

        assertIs<TripCreationResult.Failure>(result)
        assertEquals(
            true,
            TripValidationError.INVALID_ORIGIN_COORDINATES in result.errors
        )
    }

    @Test
    fun shouldRejectNegativeStartOdometer() {
        val trip = baseTrip.copy(
            startedAt = 2_000L,
            startOdometer = -10L,
            status = TripStatus.IN_PROGRESS
        )

        val result = TripFactory.create(trip)

        assertIs<TripCreationResult.Failure>(result)
        assertEquals(
            true,
            TripValidationError.INVALID_START_ODOMETER in result.errors
        )
    }

    @Test
    fun shouldRejectEndOdometerLowerThanStart() {
        val trip = baseTrip.copy(
            startedAt = 2_000L,
            startOdometer = 10_000L,
            endedAt = 3_000L,
            endOdometer = 9_900L,
            status = TripStatus.COMPLETED
        )

        val result = TripFactory.create(trip)

        assertIs<TripCreationResult.Failure>(result)
        assertEquals(
            true,
            TripValidationError.INVALID_END_ODOMETER in result.errors
        )
    }

    @Test
    fun shouldRejectCancellationWithoutReason() {
        val trip = baseTrip.copy(
            cancelledAt = 2_000L,
            status = TripStatus.CANCELLED
        )

        val result = TripFactory.create(trip)

        assertIs<TripCreationResult.Failure>(result)
        assertEquals(
            true,
            TripValidationError.INVALID_STATUS in result.errors
        )
    }

    @Test
    fun shouldRejectCancellationWithoutOdometerWhenTripStarted() {
        val trip = baseTrip.copy(
            startedAt = 2_000L,
            startOdometer = 10_000L,
            cancellationReason = "Problema mecânico",
            cancelledAt = 3_000L,
            status = TripStatus.CANCELLED
        )

        val result = TripFactory.create(trip)

        assertIs<TripCreationResult.Failure>(result)
        assertEquals(
            true,
            TripValidationError.INVALID_STATUS in result.errors
        )
    }

    @Test
    fun shouldRejectTripStartedWithoutStartOdometer() {
        val trip = baseTrip.copy(
            startedAt = 2_000L,
            status = TripStatus.IN_PROGRESS
        )

        val result = TripFactory.create(trip)

        assertIs<TripCreationResult.Failure>(result)
        assertEquals(
            true,
            TripValidationError.INVALID_STATUS in result.errors
        )
    }

    @Test
    fun shouldRejectCompletionBeforeStart() {
        val trip = baseTrip.copy(
            startedAt = 3_000L,
            startOdometer = 10_000L,
            endedAt = 2_000L,
            endOdometer = 10_100L,
            status = TripStatus.COMPLETED
        )

        val result = TripFactory.create(trip)

        assertIs<TripCreationResult.Failure>(result)
        assertEquals(
            true,
            TripValidationError.INVALID_ENDED_AT in result.errors
        )
    }

    @Test
    fun shouldNormalizeLocationAndIdentifiers() {
        val trip = baseTrip.copy(
            id = "AAAAAAAA-AAAA-AAAA-AAAA-AAAAAAAAAAAA",
            origin = origin.copy(
                description = "  Fortaleza  ",
                city = "  Fortaleza  ",
                state = " CE "
            )
        )

        val result = TripFactory.create(trip)

        assertIs<TripCreationResult.Success>(result)
        assertEquals(
            "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
            result.trip.id
        )
        assertEquals("Fortaleza", result.trip.origin.description)
        assertEquals("Fortaleza", result.trip.origin.city)
        assertEquals("CE", result.trip.origin.state)
    }
}

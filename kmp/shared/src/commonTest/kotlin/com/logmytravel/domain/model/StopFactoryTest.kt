
package com.logmytravel.domain.model

import com.logmytravel.core.result.StopCreationResult
import com.logmytravel.core.result.StopValidationError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class StopFactoryTest {

    private val validStop = Stop(
        id = "550e8400-e29b-41d4-a716-446655440000",
        tripId = "550e8400-e29b-41d4-a716-446655440001",
        location = Location(
            description = "Aeroporto de Fortaleza",
            city = "Fortaleza",
            state = "CE",
            latitude = -3.7769,
            longitude = -38.5320
        ),
        sequence = 1,
        arrivedAt = 1_750_000_000_000,
        departedAt = 1_750_000_360_000,
        createdAt = 1_749_999_000_000,
        updatedAt = 1_749_999_000_000
    )

    @Test
    fun shouldCreateValidStop() {
        val result = StopFactory.create(validStop)

        assertIs<StopCreationResult.Success>(result)
        assertEquals(validStop, result.stop)
    }

    @Test
    fun shouldRejectInvalidId() {
        val result = StopFactory.create(validStop.copy(id = "invalid"))

        assertIs<StopCreationResult.Failure>(result)
        assertEquals(
            listOf(StopValidationError.INVALID_ID),
            result.errors
        )
    }

    @Test
    fun shouldRejectInvalidTripId() {
        val result = StopFactory.create(validStop.copy(tripId = "invalid"))

        assertIs<StopCreationResult.Failure>(result)
        assertEquals(
            listOf(StopValidationError.INVALID_TRIP_ID),
            result.errors
        )
    }

    @Test
    fun shouldRejectEmptyLocation() {
        val result = StopFactory.create(
            validStop.copy(
                location = validStop.location.copy(description = "   ")
            )
        )

        assertIs<StopCreationResult.Failure>(result)
        assertEquals(
            listOf(StopValidationError.EMPTY_LOCATION),
            result.errors
        )
    }

    @Test
    fun shouldRejectPartialCoordinates() {
        val result = StopFactory.create(
            validStop.copy(
                location = validStop.location.copy(longitude = null)
            )
        )

        assertIs<StopCreationResult.Failure>(result)
        assertEquals(
            listOf(StopValidationError.INVALID_COORDINATES),
            result.errors
        )
    }

    @Test
    fun shouldRejectCoordinatesOutsideValidRange() {
        val result = StopFactory.create(
            validStop.copy(
                location = validStop.location.copy(latitude = 95.0)
            )
        )

        assertIs<StopCreationResult.Failure>(result)
        assertEquals(
            listOf(StopValidationError.INVALID_COORDINATES),
            result.errors
        )
    }

    @Test
    fun shouldRejectInvalidSequence() {
        val result = StopFactory.create(validStop.copy(sequence = 0))

        assertIs<StopCreationResult.Failure>(result)
        assertEquals(
            listOf(StopValidationError.INVALID_SEQUENCE),
            result.errors
        )
    }

    @Test
    fun shouldRejectInvalidArrivalTime() {
        val result = StopFactory.create(validStop.copy(arrivedAt = 0))

        assertIs<StopCreationResult.Failure>(result)
        assertEquals(
            listOf(StopValidationError.INVALID_ARRIVAL_TIME),
            result.errors
        )
    }

    @Test
    fun shouldRejectInvalidDepartureTime() {
        val result = StopFactory.create(validStop.copy(departedAt = -1))

        assertIs<StopCreationResult.Failure>(result)
println("Erros retornados: ${result.errors}")

assertEquals(
    listOf(StopValidationError.INVALID_DEPARTURE_TIME),
    result.errors
)
    }

    @Test
    fun shouldRejectDepartureBeforeArrival() {
        val result = StopFactory.create(
            validStop.copy(
                arrivedAt = 1_750_000_360_000,
                departedAt = 1_750_000_000_000
            )
        )

        assertIs<StopCreationResult.Failure>(result)
        assertEquals(
            listOf(StopValidationError.DEPARTURE_BEFORE_ARRIVAL),
            result.errors
        )
    }

    @Test
    fun shouldRejectUpdatedAtBeforeCreatedAt() {
        val result = StopFactory.create(
            validStop.copy(
                createdAt = 1_750_000_000_000,
                updatedAt = 1_749_999_000_000
            )
        )

        assertIs<StopCreationResult.Failure>(result)
        assertEquals(
            listOf(StopValidationError.INVALID_UPDATED_AT),
            result.errors
        )
    }

    @Test
    fun shouldNormalizeStopData() {
        val result = StopFactory.create(
            validStop.copy(
                id = validStop.id.uppercase(),
                tripId = validStop.tripId.uppercase(),
                location = Location(
                    description = "  Shopping Center  ",
                    city = "  Fortaleza  ",
                    state = "  CE  "
                )
            )
        )

        assertIs<StopCreationResult.Success>(result)

        assertEquals(validStop.id, result.stop.id)
        assertEquals(validStop.tripId, result.stop.tripId)
        assertEquals("Shopping Center", result.stop.location.description)
        assertEquals("Fortaleza", result.stop.location.city)
        assertEquals("CE", result.stop.location.state)
    }

    @Test
    fun shouldAcceptLocationWithoutCoordinates() {
        val result = StopFactory.create(
            validStop.copy(
                location = Location(description = "Posto de apoio")
            )
        )

        assertIs<StopCreationResult.Success>(result)
    }
}

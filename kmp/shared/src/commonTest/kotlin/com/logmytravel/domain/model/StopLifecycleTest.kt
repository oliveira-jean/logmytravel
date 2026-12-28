
package com.logmytravel.domain.model

import com.logmytravel.core.result.StopLifecycleError
import com.logmytravel.core.result.StopLifecycleResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class StopLifecycleTest {

    private val baseStop = Stop(
        id = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
        tripId = "11111111-1111-1111-1111-111111111111",
        location = Location("Parada em Sobral"),
        sequence = 1,
        createdAt = 1_000L,
        updatedAt = 1_000L
    )

    private fun arrivedStop(): Stop {
        return assertIs<StopLifecycleResult.Success>(
            StopLifecycle.arrive(
                stop = baseStop,
                timestamp = 2_000L
            )
        ).stop
    }

    // -----------------------------------------------------
    // ARRIVAL
    // -----------------------------------------------------

    @Test
    fun shouldRegisterArrival() {
        val result = StopLifecycle.arrive(baseStop, 2_000L)

        val stop =
            assertIs<StopLifecycleResult.Success>(result).stop

        assertEquals(2_000L, stop.arrivedAt)
        assertEquals(2_000L, stop.updatedAt)
    }

    @Test
    fun shouldRejectDuplicateArrival() {
        val result = StopLifecycle.arrive(
            arrivedStop(),
            3_000L
        )

        assertEquals(
            StopLifecycleError.ARRIVAL_ALREADY_REGISTERED,
            assertIs<StopLifecycleResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectArrivalWithInvalidTimestamp() {
        val result = StopLifecycle.arrive(baseStop, 0L)

        assertEquals(
            StopLifecycleError.INVALID_TIMESTAMP,
            assertIs<StopLifecycleResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectArrivalBeforeCreation() {
        val result = StopLifecycle.arrive(baseStop, 500L)

        assertEquals(
            StopLifecycleError.TIMESTAMP_BEFORE_CREATION,
            assertIs<StopLifecycleResult.Failure>(result).error
        )
    }

    // -----------------------------------------------------
    // DEPARTURE
    // -----------------------------------------------------

    @Test
    fun shouldRegisterDeparture() {
        val result = StopLifecycle.depart(
            arrivedStop(),
            3_000L
        )

        val stop =
            assertIs<StopLifecycleResult.Success>(result).stop

        assertEquals(2_000L, stop.arrivedAt)
        assertEquals(3_000L, stop.departedAt)
        assertEquals(3_000L, stop.updatedAt)
    }

    @Test
    fun shouldRejectDepartureWithoutArrival() {
        val result = StopLifecycle.depart(
            baseStop,
            2_000L
        )

        assertEquals(
            StopLifecycleError.ARRIVAL_NOT_REGISTERED,
            assertIs<StopLifecycleResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectDuplicateDeparture() {
        val departedStop = assertIs<StopLifecycleResult.Success>(
            StopLifecycle.depart(
                arrivedStop(),
                3_000L
            )
        ).stop

        val result = StopLifecycle.depart(
            departedStop,
            4_000L
        )

        assertEquals(
            StopLifecycleError.DEPARTURE_ALREADY_REGISTERED,
            assertIs<StopLifecycleResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectDepartureBeforeArrival() {
        val result = StopLifecycle.depart(
            arrivedStop(),
            1_500L
        )

        assertEquals(
            StopLifecycleError.TIMESTAMP_BEFORE_ARRIVAL,
            assertIs<StopLifecycleResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectDepartureWithInvalidTimestamp() {
        val result = StopLifecycle.depart(
            arrivedStop(),
            0L
        )

        assertEquals(
            StopLifecycleError.INVALID_TIMESTAMP,
            assertIs<StopLifecycleResult.Failure>(result).error
        )
    }

    // -----------------------------------------------------
    // IMMUTABILITY
    // -----------------------------------------------------

    @Test
    fun shouldPreserveOriginalStopAfterArrival() {
        val originalStop = baseStop

        val result = StopLifecycle.arrive(
            originalStop,
            2_000L
        )

        val updatedStop =
            assertIs<StopLifecycleResult.Success>(result).stop

        assertEquals(null, originalStop.arrivedAt)
        assertEquals(1_000L, originalStop.updatedAt)

        assertEquals(2_000L, updatedStop.arrivedAt)
        assertEquals(2_000L, updatedStop.updatedAt)
    }

    @Test
    fun shouldPreserveArrivalAfterDeparture() {
        val originalStop = arrivedStop()

        val result = StopLifecycle.depart(
            originalStop,
            3_000L
        )

        val updatedStop =
            assertIs<StopLifecycleResult.Success>(result).stop

        assertEquals(null, originalStop.departedAt)
        assertEquals(2_000L, originalStop.updatedAt)

        assertEquals(2_000L, updatedStop.arrivedAt)
        assertEquals(3_000L, updatedStop.departedAt)
    }
}

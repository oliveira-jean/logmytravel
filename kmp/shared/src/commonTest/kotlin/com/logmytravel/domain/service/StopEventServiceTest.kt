
package com.logmytravel.domain.service

import com.logmytravel.core.result.StopLifecycleEventResult
import com.logmytravel.core.result.StopLifecycleError
import com.logmytravel.domain.model.Location
import com.logmytravel.domain.model.Stop
import com.logmytravel.domain.model.StopEventType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class StopEventServiceTest {

    private val fixedEventId =
        "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"

    private val fixedTripId =
        "11111111-1111-1111-1111-111111111111"

    private val fixedStopId =
        "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"

    private val fixedRecordedAt = 5_000L

    private val service = StopEventService(
        idGenerator = EventIdGenerator { fixedEventId },
        clock = EventClock { fixedRecordedAt }
    )

    private val baseStop = Stop(
        id = fixedStopId,
        tripId = fixedTripId,
        location = Location("Parada em Sobral"),
        sequence = 1,
        createdAt = 1_000L,
        updatedAt = 1_000L
    )

    private fun arrivedStop(): Stop {
        return assertIs<StopLifecycleEventResult.Success>(
            service.arrive(baseStop, 2_000L)
        ).stop
    }

    // -----------------------------------------------------
    // ARRIVAL
    // -----------------------------------------------------

    @Test
    fun shouldRegisterArrivalAndGenerateEvent() {
        val result = service.arrive(baseStop, 2_000L)

        val success =
            assertIs<StopLifecycleEventResult.Success>(result)

        assertEquals(2_000L, success.stop.arrivedAt)
        assertEquals(fixedEventId, success.event.eventId)
        assertEquals(fixedTripId, success.event.tripId)
        assertEquals(fixedStopId, success.event.stopId)
        assertEquals(StopEventType.ARRIVAL, success.event.type)
        assertEquals(2_000L, success.event.occurredAt)
        assertEquals(fixedRecordedAt, success.event.recordedAt)
    }

    @Test
    fun shouldRejectDuplicateArrivalWithoutGeneratingEvent() {
        var generatedIds = 0

        val testService = StopEventService(
            idGenerator = EventIdGenerator {
                generatedIds++
                fixedEventId
            },
            clock = EventClock { fixedRecordedAt }
        )

        val alreadyArrived = arrivedStop()

        val result = testService.arrive(
            alreadyArrived,
            3_000L
        )

        assertEquals(
            StopLifecycleError.ARRIVAL_ALREADY_REGISTERED,
            assertIs<StopLifecycleEventResult.Failure>(result).error
        )

        assertEquals(0, generatedIds)
    }

    // -----------------------------------------------------
    // DEPARTURE
    // -----------------------------------------------------

    @Test
    fun shouldRegisterDepartureAndGenerateEvent() {
        val result = service.depart(
            arrivedStop(),
            3_000L
        )

        val success =
            assertIs<StopLifecycleEventResult.Success>(result)

        assertEquals(2_000L, success.stop.arrivedAt)
        assertEquals(3_000L, success.stop.departedAt)

        assertEquals(fixedEventId, success.event.eventId)
        assertEquals(StopEventType.DEPARTURE, success.event.type)
        assertEquals(3_000L, success.event.occurredAt)
        assertEquals(fixedRecordedAt, success.event.recordedAt)
    }

    @Test
    fun shouldRejectDepartureWithoutArrival() {
        val result = service.depart(baseStop, 2_000L)

        assertEquals(
            StopLifecycleError.ARRIVAL_NOT_REGISTERED,
            assertIs<StopLifecycleEventResult.Failure>(result).error
        )
    }

    // -----------------------------------------------------
    // IMMUTABILITY
    // -----------------------------------------------------

    @Test
    fun shouldPreserveOriginalStopAfterArrival() {
        val originalStop = baseStop

        val result = service.arrive(
            originalStop,
            2_000L
        )

        assertIs<StopLifecycleEventResult.Success>(result)

        assertEquals(null, originalStop.arrivedAt)
        assertEquals(1_000L, originalStop.updatedAt)
    }
}

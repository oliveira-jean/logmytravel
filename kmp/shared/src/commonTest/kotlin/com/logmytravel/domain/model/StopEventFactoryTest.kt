
package com.logmytravel.domain.model

import com.logmytravel.core.result.StopEventCreationResult
import com.logmytravel.core.result.StopEventValidationError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class StopEventFactoryTest {

    private val validEvent = StopEvent(
        eventId = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
        tripId = "11111111-1111-1111-1111-111111111111",
        stopId = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
        type = StopEventType.ARRIVAL,
        occurredAt = 1_750_000_000_000L,
        recordedAt = 1_749_999_000_000L
    )

    @Test
    fun shouldCreateValidArrivalEvent() {
        val result = StopEventFactory.create(validEvent)

        val event =
            assertIs<StopEventCreationResult.Success>(result).event

        assertEquals(StopEventType.ARRIVAL, event.type)
        assertEquals(validEvent.eventId, event.eventId)
    }

    @Test
    fun shouldCreateValidDepartureEvent() {
        val result = StopEventFactory.create(
            validEvent.copy(type = StopEventType.DEPARTURE)
        )

        val event =
            assertIs<StopEventCreationResult.Success>(result).event

        assertEquals(StopEventType.DEPARTURE, event.type)
    }

    @Test
    fun shouldRejectInvalidEventId() {
        val result = StopEventFactory.create(
            validEvent.copy(eventId = "invalid")
        )

        assertIs<StopEventCreationResult.Failure>(result).also {
            assertEquals(
                listOf(StopEventValidationError.INVALID_EVENT_ID),
                it.errors
            )
        }
    }

    @Test
    fun shouldRejectInvalidTripId() {
        val result = StopEventFactory.create(
            validEvent.copy(tripId = "invalid")
        )

        assertEquals(
            listOf(StopEventValidationError.INVALID_TRIP_ID),
            assertIs<StopEventCreationResult.Failure>(result).errors
        )
    }

    @Test
    fun shouldRejectInvalidStopId() {
        val result = StopEventFactory.create(
            validEvent.copy(stopId = "invalid")
        )

        assertEquals(
            listOf(StopEventValidationError.INVALID_STOP_ID),
            assertIs<StopEventCreationResult.Failure>(result).errors
        )
    }

    @Test
    fun shouldRejectInvalidOccurredAt() {
        val result = StopEventFactory.create(
            validEvent.copy(occurredAt = 0L)
        )

        assertEquals(
            listOf(StopEventValidationError.INVALID_OCCURRED_AT),
            assertIs<StopEventCreationResult.Failure>(result).errors
        )
    }

    @Test
    fun shouldRejectInvalidRecordedAt() {
        val result = StopEventFactory.create(
            validEvent.copy(recordedAt = -1L)
        )

        assertEquals(
            listOf(StopEventValidationError.INVALID_RECORDED_AT),
            assertIs<StopEventCreationResult.Failure>(result).errors
        )
    }

    @Test
    fun shouldAcceptRecordedAtBeforeOccurredAt() {
        val result = StopEventFactory.create(
            validEvent.copy(
                occurredAt = 2_000L,
                recordedAt = 1_000L
            )
        )

        assertIs<StopEventCreationResult.Success>(result)
    }

    @Test
    fun shouldNormalizeIdentifiers() {
        val result = StopEventFactory.create(
            validEvent.copy(
                eventId = validEvent.eventId.uppercase(),
                tripId = validEvent.tripId.uppercase(),
                stopId = validEvent.stopId.uppercase()
            )
        )

        val event =
            assertIs<StopEventCreationResult.Success>(result).event

        assertEquals(validEvent.eventId, event.eventId)
        assertEquals(validEvent.tripId, event.tripId)
        assertEquals(validEvent.stopId, event.stopId)
    }
}

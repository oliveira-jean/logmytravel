
package com.logmytravel.domain.model

import com.logmytravel.core.result.TripStopManagerError
import com.logmytravel.core.result.TripStopManagerResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class TripStopManagerTest {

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

    private fun createStop(
        id: String,
        sequence: Int,
        arrivedAt: Long? = null,
        departedAt: Long? = null
    ) = Stop(
        id = id,
        tripId = baseTrip.id,
        location = Location("Parada $sequence"),
        sequence = sequence,
        arrivedAt = arrivedAt,
        departedAt = departedAt,
        createdAt = 1_000L,
        updatedAt = 1_000L
    )

    private val stop1 = createStop(
        "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa", 1
    )

    private val stop2 = createStop(
        "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb", 2
    )

    private val stop3 = createStop(
        "cccccccc-cccc-cccc-cccc-cccccccccccc", 3
    )

    // -----------------------------------------------------
    // ADD
    // -----------------------------------------------------

    @Test
    fun shouldAddValidStop() {
        val result = TripStopManager.addStop(
            baseTrip,
            listOf(stop1),
            stop2
        )

        val stops =
            assertIs<TripStopManagerResult.Success>(result).stops

        assertEquals(2, stops.size)
        assertEquals(stop2.id, stops[1].id)
    }

    @Test
    fun shouldRejectDuplicateStopId() {
        val result = TripStopManager.addStop(
            baseTrip,
            listOf(stop1),
            stop1
        )

        assertEquals(
            TripStopManagerError.DUPLICATE_STOP_ID,
            assertIs<TripStopManagerResult.Failure>(result).error
        )
    }

    @Test
    fun shouldAssignNextSequenceWhenAddingStop() {
        // A sequência recebida será ignorada pelo gerenciador.
        val newStop = stop2.copy(sequence = 1)

        val result = TripStopManager.addStop(
            baseTrip,
            listOf(stop1),
            newStop
        )

        val stops =
            assertIs<TripStopManagerResult.Success>(result).stops

        assertEquals(2, stops.size)
        assertEquals(stop1.id, stops[0].id)
        assertEquals(1, stops[0].sequence)
        assertEquals(newStop.id, stops[1].id)
        assertEquals(2, stops[1].sequence)
    }

    @Test
    fun shouldRejectAddingStopWhenCurrentSequenceHasGap() {
        val invalidStops = listOf(
            stop1,
            stop2.copy(sequence = 3)
        )

        val result = TripStopManager.addStop(
            baseTrip,
            invalidStops,
            stop3
        )

        assertEquals(
            TripStopManagerError.INVALID_STOP_ORDER,
            assertIs<TripStopManagerResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectStopFromAnotherTrip() {
        val foreignStop = stop2.copy(
            tripId = "99999999-9999-9999-9999-999999999999"
        )

        val result = TripStopManager.addStop(
            baseTrip,
            emptyList(),
            foreignStop
        )

        assertEquals(
            TripStopManagerError.STOP_BELONGS_TO_ANOTHER_TRIP,
            assertIs<TripStopManagerResult.Failure>(result).error
        )
    }

    // -----------------------------------------------------
    // REMOVE
    // -----------------------------------------------------

    @Test
    fun shouldRemoveUnvisitedStop() {
        val result = TripStopManager.removeStop(
            baseTrip,
            listOf(stop1, stop2),
            stop1.id
        )

        val stops =
            assertIs<TripStopManagerResult.Success>(result).stops

        assertEquals(1, stops.size)
        assertEquals(stop2.id, stops.single().id)
    }

    @Test
    fun shouldRenumberStopsAfterRemovingOne() {
        val result = TripStopManager.removeStop(
            baseTrip,
            listOf(stop1, stop2, stop3),
            stop2.id
        )

        val stops =
            assertIs<TripStopManagerResult.Success>(result).stops

        assertEquals(2, stops.size)
        assertEquals(stop1.id, stops[0].id)
        assertEquals(1, stops[0].sequence)
        assertEquals(stop3.id, stops[1].id)
        assertEquals(2, stops[1].sequence)
    }

    @Test
    fun shouldRejectRemovingVisitedStop() {
        val visitedStop = stop1.copy(
            arrivedAt = 2_000L,
            updatedAt = 2_000L
        )
        val result = TripStopManager.removeStop(
            baseTrip,
            listOf(visitedStop),
            visitedStop.id
        )

        assertEquals(
            TripStopManagerError.STOP_ALREADY_VISITED,
            assertIs<TripStopManagerResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectRemovingUnknownStop() {
        val result = TripStopManager.removeStop(
            baseTrip,
            listOf(stop1),
            stop3.id
        )

        assertEquals(
            TripStopManagerError.STOP_NOT_FOUND,
            assertIs<TripStopManagerResult.Failure>(result).error
        )
    }

    // -----------------------------------------------------
    // REORDER
    // -----------------------------------------------------

    @Test
    fun shouldReorderStops() {
        val result = TripStopManager.reorderStops(
            baseTrip,
            listOf(stop1, stop2, stop3),
            listOf(stop3.id, stop1.id, stop2.id)
        )

        val stops =
            assertIs<TripStopManagerResult.Success>(result).stops

        assertEquals(stop3.id, stops[0].id)
        assertEquals(1, stops[0].sequence)

        assertEquals(stop1.id, stops[1].id)
        assertEquals(2, stops[1].sequence)

        assertEquals(stop2.id, stops[2].id)
        assertEquals(3, stops[2].sequence)
    }

    @Test
    fun shouldRejectReorderingVisitedStop() {
        val visitedStop = stop1.copy(
            arrivedAt = 2_000L,
            updatedAt = 2_000L
        )

        val result = TripStopManager.reorderStops(
            baseTrip,
            listOf(visitedStop, stop2),
            listOf(stop2.id, visitedStop.id)
        )

        assertEquals(
            TripStopManagerError.STOP_ALREADY_VISITED,
            assertIs<TripStopManagerResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectInvalidReorderList() {
        val result = TripStopManager.reorderStops(
            baseTrip,
            listOf(stop1, stop2),
            listOf(stop1.id, stop1.id)
        )

        assertEquals(
            TripStopManagerError.INVALID_STOP_ORDER,
            assertIs<TripStopManagerResult.Failure>(result).error
        )
    }

    // -----------------------------------------------------
    // UPDATE
    // -----------------------------------------------------

    @Test
    fun shouldUpdateUnvisitedStop() {
        val updatedStop = stop1.copy(
            location = Location("Novo endereço")
        )

        val result = TripStopManager.updateStop(
            baseTrip,
            listOf(stop1),
            updatedStop
        )

        val stops =
            assertIs<TripStopManagerResult.Success>(result).stops

        assertEquals("Novo endereço", stops.single().location.description)
    }

    @Test
    fun shouldRejectUpdatingVisitedStop() {
        val visitedStop = stop1.copy(
            arrivedAt = 2_000L,
            updatedAt = 2_000L
        )

        val result = TripStopManager.updateStop(
            baseTrip,
            listOf(visitedStop),
            visitedStop.copy(location = Location("Alteração"))
        )

        assertEquals(
            TripStopManagerError.STOP_ALREADY_VISITED,
            assertIs<TripStopManagerResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectChangingSequenceDuringUpdate() {
        val result = TripStopManager.updateStop(
            baseTrip,
            listOf(stop1),
            stop1.copy(sequence = 5)
        )

        assertEquals(
            TripStopManagerError.INVALID_SEQUENCE,
            assertIs<TripStopManagerResult.Failure>(result).error
        )
    }

    @Test
fun shouldRejectChangingCreatedAtDuringUpdate() {
    val updatedStop = stop1.copy(
        createdAt = 500L
    )

    val result = TripStopManager.updateStop(
        baseTrip,
        listOf(stop1),
        updatedStop
    )

    assertEquals(
        TripStopManagerError.CREATED_AT_IMMUTABLE,
        assertIs<TripStopManagerResult.Failure>(result).error
    )
}

@Test
fun shouldRejectOlderUpdatedAtDuringUpdate() {
    val existingStop = stop1.copy(
        updatedAt = 5_000L
    )

    val updatedStop = existingStop.copy(
        updatedAt = 4_000L
    )

    val result = TripStopManager.updateStop(
        baseTrip,
        listOf(existingStop),
        updatedStop
    )

    assertEquals(
        TripStopManagerError.INVALID_UPDATED_AT,
        assertIs<TripStopManagerResult.Failure>(result).error
    )
}

@Test
fun shouldAllowSameUpdatedAtDuringUpdate() {
    val updatedStop = stop1.copy(
        location = Location("Novo endereço"),
        updatedAt = stop1.updatedAt
    )

    val result = TripStopManager.updateStop(
        baseTrip,
        listOf(stop1),
        updatedStop
    )

    val stops =
        assertIs<TripStopManagerResult.Success>(result).stops

    assertEquals(updatedStop, stops.single())
}

@Test
fun shouldAllowNewerUpdatedAtDuringUpdate() {
    val updatedStop = stop1.copy(
        location = Location("Novo endereço"),
        updatedAt = stop1.updatedAt + 1_000L
    )

    val result = TripStopManager.updateStop(
        baseTrip,
        listOf(stop1),
        updatedStop
    )

    val stops =
        assertIs<TripStopManagerResult.Success>(result).stops

    assertEquals(updatedStop, stops.single())
}
    // -----------------------------------------------------
    // TRIP STATE
    // -----------------------------------------------------

    @Test
    fun shouldRejectAddingStopToCompletedTrip() {
        val completedTrip = baseTrip.copy(
            startedAt = 2_000L,
            startOdometer = 10_000L,
            endedAt = 3_000L,
            endOdometer = 10_150L,
            status = TripStatus.COMPLETED
        )

        val result = TripStopManager.addStop(
            completedTrip,
            emptyList(),
            stop1
        )

        assertEquals(
            TripStopManagerError.TRIP_NOT_EDITABLE,
            assertIs<TripStopManagerResult.Failure>(result).error
        )
    }

    @Test
    fun shouldRejectAddingStopToCancelledTrip() {
        val cancelledTrip = baseTrip.copy(
            cancellationReason = "Viagem cancelada",
            cancelledAt = 2_000L,
            status = TripStatus.CANCELLED
        )

        val result = TripStopManager.addStop(
            cancelledTrip,
            emptyList(),
            stop1
        )

        assertEquals(
            TripStopManagerError.TRIP_NOT_EDITABLE,
            assertIs<TripStopManagerResult.Failure>(result).error
        )
    }

    // -----------------------------------------------------
    // IMMUTABILITY
    // -----------------------------------------------------

    @Test
    fun shouldPreserveOriginalStopsAfterAdding() {
        val originalStops = listOf(stop1)

        val result = TripStopManager.addStop(
            baseTrip,
            originalStops,
            stop2
        )

        val updatedStops =
            assertIs<TripStopManagerResult.Success>(result).stops

        assertEquals(1, originalStops.size)
        assertEquals(2, updatedStops.size)
    }
}

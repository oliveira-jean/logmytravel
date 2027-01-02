
package com.logmytravel.domain.model

import com.logmytravel.core.result.TripStopManagerError
import com.logmytravel.core.result.TripStopManagerResult

/**
 * Gerencia as paradas associadas a uma viagem.
 *
 * Não realiza persistência. Recebe o estado atual e retorna
 * uma nova lista validada.
 */
object TripStopManager {

    /**
     * Adiciona uma parada à viagem.
     */
    fun addStop(
        trip: Trip,
        currentStops: List<Stop>,
        newStop: Stop
    ): TripStopManagerResult {

        if (!isTripValid(trip)) {
            return failure(TripStopManagerError.INVALID_TRIP)
        }

        if (!isEditable(trip)) {
            return failure(TripStopManagerError.TRIP_NOT_EDITABLE)
        }

        // A sequência é definida pelo gerenciador.
        val normalizedNewStop = newStop.copy(
            sequence = currentStops.size + 1
        )

        if (!isValidStop(normalizedNewStop)) {
            return failure(TripStopManagerError.INVALID_STOP)
        }

        if (newStop.tripId != trip.id) {
            return failure(
                TripStopManagerError.STOP_BELONGS_TO_ANOTHER_TRIP
            )
        }

        if (currentStops.any { it.id == newStop.id }) {
            return failure(TripStopManagerError.DUPLICATE_STOP_ID)
        }

        if (!areCurrentStopsValid(trip, currentStops)) {
            return failure(TripStopManagerError.INVALID_STOP_ORDER)
        }

        return success(
            currentStops + normalizedNewStop
        )
    }

    /**
     * Remove uma parada que ainda não foi visitada.
     */
    fun removeStop(
        trip: Trip,
        currentStops: List<Stop>,
        stopId: String
    ): TripStopManagerResult {

        if (!isTripValid(trip)) {
            return failure(TripStopManagerError.INVALID_TRIP)
        }

        if (!isEditable(trip)) {
            return failure(TripStopManagerError.TRIP_NOT_EDITABLE)
        }

        if (!areCurrentStopsValid(trip, currentStops)) {
            return failure(TripStopManagerError.INVALID_STOP_ORDER)
        }

        val stop = currentStops.find { it.id == stopId }
            ?: return failure(TripStopManagerError.STOP_NOT_FOUND)

        if (isVisited(stop)) {
            return failure(TripStopManagerError.STOP_ALREADY_VISITED)
        }

        // Remove a parada solicitada.
        val remainingStops = currentStops.filterNot { it.id == stopId }

        // Renumera as paradas restantes, preservando sua ordem.
        val renumberedStops = remainingStops.mapIndexed { index, stop ->
            stop.copy(sequence = index + 1)
        }

        return success(renumberedStops)
    }

    /**
     * Reorganiza a sequência das paradas.
     *
     * Não permite reposicionar paradas que já foram visitadas.
     */
    fun reorderStops(
        trip: Trip,
        currentStops: List<Stop>,
        orderedStopIds: List<String>
    ): TripStopManagerResult {

        if (!isTripValid(trip)) {
            return failure(TripStopManagerError.INVALID_TRIP)
        }

        if (!isEditable(trip)) {
            return failure(TripStopManagerError.TRIP_NOT_EDITABLE)
        }

        if (!areCurrentStopsValid(trip, currentStops)) {
            return failure(TripStopManagerError.INVALID_STOP_ORDER)
        }

        if (
            orderedStopIds.size != currentStops.size ||
            orderedStopIds.toSet().size != orderedStopIds.size ||
            orderedStopIds.toSet() != currentStops.map { it.id }.toSet()
        ) {
            return failure(TripStopManagerError.INVALID_STOP_ORDER)
        }

        val orderedStops = orderedStopIds.map { id ->
            currentStops.first { it.id == id }
        }

        if (orderedStops.any { isVisited(it) }) {
            return failure(TripStopManagerError.STOP_ALREADY_VISITED)
        }

        val updatedStops = orderedStops.mapIndexed { index, stop ->
            stop.copy(sequence = index + 1)
        }

        return success(updatedStops)
    }

    /**
     * Atualiza uma parada sem permitir alteração de identidade,
     * viagem ou sequência por esta operação.
     */
    fun updateStop(
        trip: Trip,
        currentStops: List<Stop>,
        updatedStop: Stop
    ): TripStopManagerResult {

        if (!isTripValid(trip)) {
            return failure(TripStopManagerError.INVALID_TRIP)
        }

        if (!isEditable(trip)) {
            return failure(TripStopManagerError.TRIP_NOT_EDITABLE)
        }

        if (!areCurrentStopsValid(trip, currentStops)) {
            return failure(TripStopManagerError.INVALID_STOP_ORDER)
        }

        val index = currentStops.indexOfFirst {
            it.id == updatedStop.id
        }

        if (index < 0) {
            return failure(TripStopManagerError.STOP_NOT_FOUND)
        }

        val existingStop = currentStops[index]

        if (isVisited(existingStop)) {
            return failure(TripStopManagerError.STOP_ALREADY_VISITED)
        }

        if (!isValidStop(updatedStop)) {
            return failure(TripStopManagerError.INVALID_STOP)
        }

        if (updatedStop.tripId != trip.id) {
            return failure(
                TripStopManagerError.STOP_BELONGS_TO_ANOTHER_TRIP
            )
        }
        if (updatedStop.sequence != existingStop.sequence) {
            return failure(TripStopManagerError.INVALID_SEQUENCE)
        }

        // A data original de criação da parada é imutável.
        if (updatedStop.createdAt != existingStop.createdAt) {
            return failure(TripStopManagerError.CREATED_AT_IMMUTABLE)
        }

        // A data de atualização não pode retroceder.
        if (updatedStop.updatedAt < existingStop.updatedAt) {
            return failure(TripStopManagerError.INVALID_UPDATED_AT)
        }

        val updatedStops = currentStops.toMutableList()
        updatedStops[index] = updatedStop

        return success(updatedStops)
    }

    private fun isTripValid(trip: Trip): Boolean {
        return TripFactory.create(trip) is
            com.logmytravel.core.result.TripCreationResult.Success
    }

    private fun isValidStop(stop: Stop): Boolean {
        return StopFactory.create(stop) is
            com.logmytravel.core.result.StopCreationResult.Success
    }

    private fun isEditable(trip: Trip): Boolean {
        return trip.status == TripStatus.DRAFT ||
               trip.status == TripStatus.IN_PROGRESS
    }

    private fun isVisited(stop: Stop): Boolean {
        return stop.arrivedAt != null ||
               stop.departedAt != null
    }

    private fun areCurrentStopsValid(
        trip: Trip,
        stops: List<Stop>
    ): Boolean {

        if (stops.map { it.id }.toSet().size != stops.size) {
            return false
        }
        if (stops.withIndex().any { (index, stop) ->
                stop.sequence != index + 1
            }
        ) {
            return false
        }

        if (stops.map { it.sequence }.toSet().size != stops.size) {
            return false
        }

        return stops.all { stop ->
            stop.tripId == trip.id &&
            isValidStop(stop)
        }
    }

    private fun success(
        stops: List<Stop>
    ): TripStopManagerResult {
        return TripStopManagerResult.Success(stops.toList())
    }

    private fun failure(
        error: TripStopManagerError
    ): TripStopManagerResult {
        return TripStopManagerResult.Failure(error)
    }
}


package com.logmytravel.domain.model

import com.logmytravel.core.result.StopLifecycleError
import com.logmytravel.core.result.StopLifecycleResult

/**
 * Gerencia os eventos de chegada e saída de uma parada.
 *
 * Implementação independente de banco de dados e conectividade.
 */
object StopLifecycle {

    /**
     * Registra a chegada à parada.
     */
    fun arrive(
        stop: Stop,
        timestamp: Long
    ): StopLifecycleResult {

        if (!isValidStop(stop)) {
            return failure(StopLifecycleError.INVALID_STOP_DATA)
        }

        if (stop.arrivedAt != null) {
            return failure(
                StopLifecycleError.ARRIVAL_ALREADY_REGISTERED
            )
        }

        if (timestamp <= 0) {
            return failure(StopLifecycleError.INVALID_TIMESTAMP)
        }

        if (timestamp < stop.createdAt) {
            return failure(
                StopLifecycleError.TIMESTAMP_BEFORE_CREATION
            )
        }

        if (timestamp < stop.updatedAt) {
            return failure(StopLifecycleError.INVALID_TIMESTAMP)
        }

        val updatedStop = stop.copy(
            arrivedAt = timestamp,
            updatedAt = timestamp
        )

        return success(updatedStop)
    }

    /**
     * Registra a saída da parada.
     */
    fun depart(
        stop: Stop,
        timestamp: Long
    ): StopLifecycleResult {

        if (!isValidStop(stop)) {
            return failure(StopLifecycleError.INVALID_STOP_DATA)
        }

        if (stop.arrivedAt == null) {
            return failure(
                StopLifecycleError.ARRIVAL_NOT_REGISTERED
            )
        }

        if (stop.departedAt != null) {
            return failure(
                StopLifecycleError.DEPARTURE_ALREADY_REGISTERED
            )
        }

        if (timestamp <= 0) {
            return failure(StopLifecycleError.INVALID_TIMESTAMP)
        }

        if (timestamp < stop.createdAt) {
            return failure(
                StopLifecycleError.TIMESTAMP_BEFORE_CREATION
            )
        }

        if (timestamp < stop.arrivedAt) {
            return failure(
                StopLifecycleError.TIMESTAMP_BEFORE_ARRIVAL
            )
        }

        if (timestamp < stop.updatedAt) {
            return failure(StopLifecycleError.INVALID_TIMESTAMP)
        }

        val updatedStop = stop.copy(
            departedAt = timestamp,
            updatedAt = timestamp
        )

        return success(updatedStop)
    }

    private fun isValidStop(stop: Stop): Boolean {
        return StopFactory.create(stop) is
            com.logmytravel.core.result.StopCreationResult.Success
    }

    private fun success(stop: Stop): StopLifecycleResult {
        return StopLifecycleResult.Success(stop)
    }

    private fun failure(
        error: StopLifecycleError
    ): StopLifecycleResult {
        return StopLifecycleResult.Failure(error)
    }
}

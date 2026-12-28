
package com.logmytravel.domain.service

import com.logmytravel.core.result.StopEventCreationResult
import com.logmytravel.core.result.StopLifecycleError
import com.logmytravel.core.result.StopLifecycleEventResult
import com.logmytravel.core.result.StopLifecycleResult
import com.logmytravel.domain.model.Stop
import com.logmytravel.domain.model.StopEvent
import com.logmytravel.domain.model.StopEventType
import com.logmytravel.domain.model.StopLifecycle
import com.logmytravel.domain.model.StopEventFactory

/**
 * Coordena eventos operacionais de uma parada.
 *
 * Não realiza persistência nem sincronização.
 */
class StopEventService(
    private val idGenerator: EventIdGenerator,
    private val clock: EventClock
) {

    /**
     * Registra chegada e produz o evento ARRIVAL.
     */
    fun arrive(
        stop: Stop,
        occurredAt: Long
    ): StopLifecycleEventResult {

        val lifecycleResult = StopLifecycle.arrive(
            stop = stop,
            timestamp = occurredAt
        )

        if (lifecycleResult is StopLifecycleResult.Failure) {
            return StopLifecycleEventResult.Failure(
                lifecycleResult.error
            )
        }

        lifecycleResult as StopLifecycleResult.Success

        val event = StopEvent(
            eventId = idGenerator.generate(),
            tripId = stop.tripId,
            stopId = stop.id,
            type = StopEventType.ARRIVAL,
            occurredAt = occurredAt,
            recordedAt = clock.now()
        )

        return when (val validation = StopEventFactory.create(event)) {
            is StopEventCreationResult.Success ->
                StopLifecycleEventResult.Success(
                    stop = lifecycleResult.stop,
                    event = validation.event
                )

            is StopEventCreationResult.Failure ->
                StopLifecycleEventResult.Failure(
                    StopLifecycleError.INVALID_STOP_DATA
                )
        }
    }

    /**
     * Registra saída e produz o evento DEPARTURE.
     */
    fun depart(
        stop: Stop,
        occurredAt: Long
    ): StopLifecycleEventResult {

        val lifecycleResult = StopLifecycle.depart(
            stop = stop,
            timestamp = occurredAt
        )

        if (lifecycleResult is StopLifecycleResult.Failure) {
            return StopLifecycleEventResult.Failure(
                lifecycleResult.error
            )
        }

        lifecycleResult as StopLifecycleResult.Success

        val event = StopEvent(
            eventId = idGenerator.generate(),
            tripId = stop.tripId,
            stopId = stop.id,
            type = StopEventType.DEPARTURE,
            occurredAt = occurredAt,
            recordedAt = clock.now()
        )

        return when (val validation = StopEventFactory.create(event)) {
            is StopEventCreationResult.Success ->
                StopLifecycleEventResult.Success(
                    stop = lifecycleResult.stop,
                    event = validation.event
                )

            is StopEventCreationResult.Failure ->
                StopLifecycleEventResult.Failure(
                    StopLifecycleError.INVALID_STOP_DATA
                )
        }
    }
}

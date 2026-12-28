
package com.logmytravel.domain.usecase

import com.logmytravel.core.result.VehicleCreationResult
import com.logmytravel.data.serialization.VehiclePayloadSerializer
import com.logmytravel.domain.factory.PendingOperationFactory
import com.logmytravel.domain.model.AggregateType
import com.logmytravel.domain.model.OperationStatus
import com.logmytravel.domain.model.OperationType
import com.logmytravel.domain.model.PendingOperationCreationResult
import com.logmytravel.domain.model.VehicleFactory
import com.logmytravel.domain.repository.VehicleOutboxPersistenceResult
import com.logmytravel.domain.repository.VehicleOutboxRepository
import com.logmytravel.domain.service.EventClock
import com.logmytravel.domain.service.EventIdGenerator

/**
 * Coordena a criação de um veículo e sua operação na Outbox.
 *
 * A persistência dos dois registros deve ser atômica.
 */
class CreateVehicleUseCase(
    private val vehicleOutboxRepository: VehicleOutboxRepository,
    private val idGenerator: EventIdGenerator,
    private val clock: EventClock
) {

    suspend fun execute(
        command: CreateVehicleCommand
    ): CreateVehicleResult {

        val timestamp = clock.now()
        val vehicleId = idGenerator.generate()

        val vehicle = when (
            val result = VehicleFactory.create(
                id = vehicleId,
                tenantId = command.tenantId,
                model = command.model,
                plate = command.plate,
                createdAt = timestamp,
                updatedAt = timestamp
            )
        ) {
            is VehicleCreationResult.Success -> result.vehicle

            is VehicleCreationResult.Failure ->
                return CreateVehicleResult.ValidationFailure(
                    errors = result.errors
                )
        }

        val operationId = idGenerator.generate()

        val operation = when (
            val result = PendingOperationFactory.create(
                operationId = operationId,
                tenantId = vehicle.tenantId,
                aggregateType = AggregateType.VEHICLE,
                aggregateId = vehicle.id,
                operationType = OperationType.CREATE,
                payload = VehiclePayloadSerializer.serialize(vehicle),
                createdAt = timestamp,
                status = OperationStatus.PENDING
            )
        ) {
            is PendingOperationCreationResult.Success ->
                result.operation

            is PendingOperationCreationResult.Failure ->
                return CreateVehicleResult.OperationValidationFailure(
                    errors = result.errors
                )
        }

        return when (
            val persistenceResult =
                vehicleOutboxRepository.insertVehicleWithOperation(
                    vehicle = vehicle,
                    operation = operation
                )
        ) {
            VehicleOutboxPersistenceResult.Success ->
                CreateVehicleResult.Success(vehicle)

            is VehicleOutboxPersistenceResult.Failure ->
                CreateVehicleResult.PersistenceFailure(
                    error = persistenceResult.error
                )
        }
    }
}

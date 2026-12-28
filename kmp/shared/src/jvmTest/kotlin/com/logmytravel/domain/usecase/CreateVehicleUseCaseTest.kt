
package com.logmytravel.domain.usecase

import com.logmytravel.domain.model.PendingOperation
import com.logmytravel.domain.model.Vehicle
import com.logmytravel.domain.repository.VehicleOutboxRepository
import com.logmytravel.domain.repository.VehicleOutboxPersistenceResult
import com.logmytravel.domain.repository.VehicleOutboxPersistenceError
import com.logmytravel.domain.service.EventClock
import com.logmytravel.domain.service.EventIdGenerator
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertContains

class CreateVehicleUseCaseTest {

    private val vehicleId =
        "550e8400-e29b-41d4-a716-446655440000"

    private val tenantId =
        "550e8400-e29b-41d4-a716-446655440001"

    private val operationId =
        "550e8400-e29b-41d4-a716-446655440002"

    private val timestamp = 1798300000000L

    private class FakeVehicleOutboxRepository(
        var result: VehicleOutboxPersistenceResult =
            VehicleOutboxPersistenceResult.Success
    ) : VehicleOutboxRepository {

        var savedVehicle: Vehicle? = null
        var savedOperation: PendingOperation? = null
        var callCount = 0

        override suspend fun insertVehicleWithOperation(
            vehicle: Vehicle,
            operation: PendingOperation
        ): VehicleOutboxPersistenceResult {

            callCount++

            if (result is VehicleOutboxPersistenceResult.Success) {
                savedVehicle = vehicle
                savedOperation = operation
            }

            return result
        }
    }

    private class SequentialIdGenerator(
        private val ids: List<String>
    ) : EventIdGenerator {

        var callCount = 0

        override fun generate(): String {
            return ids[callCount++]
        }
    }

    private class FixedClock(
        private val timestamp: Long
    ) : EventClock {

        override fun now(): Long = timestamp
    }

    @Test
    fun shouldCreateVehicleAndOutboxOperationSuccessfully() = runTest {

        val repository = FakeVehicleOutboxRepository()

        val idGenerator = SequentialIdGenerator(
            listOf(vehicleId, operationId)
        )

        val useCase = CreateVehicleUseCase(
            vehicleOutboxRepository = repository,
            idGenerator = idGenerator,
            clock = FixedClock(timestamp)
        )

        val result = useCase.execute(
            CreateVehicleCommand(
                tenantId = tenantId,
                model = "Toyota Corolla",
                plate = "ABC1D23"
            )
        )

        assertIs<CreateVehicleResult.Success>(result)

        assertNotNull(repository.savedVehicle)
        assertNotNull(repository.savedOperation)

        assertEquals(vehicleId, repository.savedVehicle?.id)
        assertEquals(tenantId, repository.savedVehicle?.tenantId)
        assertEquals("Toyota Corolla", repository.savedVehicle?.model)
        assertEquals("ABC1D23", repository.savedVehicle?.plate)

        assertEquals(operationId, repository.savedOperation?.operationId)
        assertEquals(vehicleId, repository.savedOperation?.aggregateId)
        assertEquals(tenantId, repository.savedOperation?.tenantId)

        assertEquals(1, repository.callCount)
        assertEquals(2, idGenerator.callCount)
    }

    @Test
    fun shouldNotPersistWhenVehicleValidationFails() = runTest {

        val repository = FakeVehicleOutboxRepository()

        val idGenerator = SequentialIdGenerator(
            listOf(vehicleId, operationId)
        )

        val useCase = CreateVehicleUseCase(
            vehicleOutboxRepository = repository,
            idGenerator = idGenerator,
            clock = FixedClock(timestamp)
        )

        val result = useCase.execute(
            CreateVehicleCommand(
                tenantId = tenantId,
                model = "",
                plate = "ABC1D23"
            )
        )

        assertIs<CreateVehicleResult.ValidationFailure>(result)

        assertEquals(0, repository.callCount)
        assertNull(repository.savedVehicle)
        assertNull(repository.savedOperation)

        // O segundo ID não deve ser gerado.
        assertEquals(1, idGenerator.callCount)
    }

    @Test
    fun shouldReturnPersistenceFailureWhenRepositoryFails() = runTest {

        val repository = FakeVehicleOutboxRepository(
            result = VehicleOutboxPersistenceResult.Failure(
                VehicleOutboxPersistenceError.DATABASE_ERROR
            )
        )

        val idGenerator = SequentialIdGenerator(
            listOf(vehicleId, operationId)
        )

        val useCase = CreateVehicleUseCase(
            vehicleOutboxRepository = repository,
            idGenerator = idGenerator,
            clock = FixedClock(timestamp)
        )

        val result = useCase.execute(
            CreateVehicleCommand(
                tenantId = tenantId,
                model = "Honda Civic",
                plate = "ABC1D23"
            )
        )

        assertIs<CreateVehicleResult.PersistenceFailure>(result)

assertEquals(
    VehicleOutboxPersistenceError.DATABASE_ERROR,
    result.error
)

        assertEquals(1, repository.callCount)
    }

    @Test
    fun shouldPersistVersionedVehiclePayload() = runTest {

        val repository = FakeVehicleOutboxRepository()

        val idGenerator = SequentialIdGenerator(
            listOf(vehicleId, operationId)
        )

        val useCase = CreateVehicleUseCase(
            vehicleOutboxRepository = repository,
            idGenerator = idGenerator,
            clock = FixedClock(timestamp)
        )

        val result = useCase.execute(
            CreateVehicleCommand(
                tenantId = tenantId,
                model = "Honda Civic",
                plate = "ABC1D23"
            )
        )

        assertIs<CreateVehicleResult.Success>(result)

        val operation = repository.savedOperation
        assertNotNull(operation)

        assertContains(operation.payload, "\"schemaVersion\":1")
        assertContains(operation.payload, "\"entityType\":\"VEHICLE\"")
        assertContains(operation.payload, vehicleId)
        assertContains(operation.payload, "Honda Civic")
        assertContains(operation.payload, "ABC1D23")
    }
}

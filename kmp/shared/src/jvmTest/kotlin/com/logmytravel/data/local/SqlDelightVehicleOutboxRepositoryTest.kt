
package com.logmytravel.data.local

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.logmytravel.database.LogMyTravelDatabase
import com.logmytravel.domain.model.AggregateType
import com.logmytravel.domain.model.OperationStatus
import com.logmytravel.domain.model.OperationType
import com.logmytravel.domain.model.PendingOperation
import com.logmytravel.domain.model.Vehicle
import com.logmytravel.domain.repository.VehicleOutboxPersistenceResult
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest

class SqlDelightVehicleOutboxRepositoryTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: LogMyTravelDatabase
    private lateinit var repository: SqlDelightVehicleOutboxRepository

    @BeforeTest
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)

        LogMyTravelDatabase.Schema.create(driver).value

        database = LogMyTravelDatabase(driver)
        repository = SqlDelightVehicleOutboxRepository(database)
    }

    @AfterTest
    fun teardown() {
        driver.close()
    }

    private fun createVehicle(
        id: String = "11111111-1111-1111-1111-111111111111",
        tenantId: String = "22222222-2222-2222-2222-222222222222"
    ) = Vehicle(
        id = id,
        tenantId = tenantId,
        model = "Toyota Corolla",
        plate = "ABC1D23",
        createdAt = 1000L,
        updatedAt = 1000L
    )

    private fun createOperation(
        operationId: String = "55555555-5555-5555-5555-555555555555",
        tenantId: String = "22222222-2222-2222-2222-222222222222",
        aggregateId: String = "11111111-1111-1111-1111-111111111111"
    ) = PendingOperation(
        operationId = operationId,
        tenantId = tenantId,
        aggregateType = AggregateType.VEHICLE,
        aggregateId = aggregateId,
        operationType = OperationType.CREATE,
        payload = """{"model":"Toyota Corolla","plate":"ABC1D23"}""",
        createdAt = 1000L,
        status = OperationStatus.PENDING
    )

private suspend fun assertRejectedWithoutPersistence(
    vehicle: Vehicle,
    operation: PendingOperation
) {
    val result = repository.insertVehicleWithOperation(
        vehicle = vehicle,
        operation = operation
    )

    assertEquals(
        VehicleOutboxPersistenceResult.Failure(
            com.logmytravel.domain.repository.VehicleOutboxPersistenceError
                .CONSTRAINT_VIOLATION
        ),
        result
    )

    val storedVehicle = database.vehicleQueries.selectById(
        id = vehicle.id,
        tenant_id = vehicle.tenantId
    ).executeAsOneOrNull()

    val storedOperation = database.pendingOperationQueries
        .selectOperationById(
            operation_id = operation.operationId,
            tenant_id = operation.tenantId
        ).executeAsOneOrNull()

    assertNull(storedVehicle)
    assertNull(storedOperation)
}

@Test
fun shouldPersistVehicleAndOutboxOperationAtomically() = runTest {
        val vehicle = createVehicle()
        val operation = createOperation()

        val result = repository.insertVehicleWithOperation(
            vehicle = vehicle,
            operation = operation
        )

        assertEquals(
            VehicleOutboxPersistenceResult.Success,
            result
        )

        val storedVehicle = database.vehicleQueries.selectById(
            id = vehicle.id,
            tenant_id = vehicle.tenantId
        ).executeAsOneOrNull()

        val storedOperation = database.pendingOperationQueries
            .selectOperationById(
                operation_id = operation.operationId,
                tenant_id = operation.tenantId
            ).executeAsOneOrNull()

        assertEquals(vehicle.model, storedVehicle?.model)
        assertEquals(operation.operationId, storedOperation?.operation_id)
    }

    @Test
    fun shouldRollbackVehicleWhenOutboxInsertFails() = runTest {
        val vehicle = createVehicle()

        // Cria previamente uma operação com o mesmo ID.
        val existingOperation = createOperation()

        database.pendingOperationQueries.insertOperation(
            operation_id = existingOperation.operationId,
            tenant_id = existingOperation.tenantId,
            aggregate_type = existingOperation.aggregateType.name,
            aggregate_id = existingOperation.aggregateId,
            operation_type = existingOperation.operationType.name,
            payload = existingOperation.payload,
            created_at = existingOperation.createdAt,
            status = existingOperation.status.name,
            retry_count = existingOperation.retryCount.toLong(),
            last_attempt_at = existingOperation.lastAttemptAt,
            last_error = existingOperation.lastError
        )

        // Tenta gravar outro veículo junto à operação duplicada.
        val result = repository.insertVehicleWithOperation(
            vehicle = vehicle,
            operation = existingOperation
        )

        assertIs<VehicleOutboxPersistenceResult.Failure>(result)

        // O veículo deve ter sido revertido pelo rollback.
        val storedVehicle = database.vehicleQueries.selectById(
            id = vehicle.id,
            tenant_id = vehicle.tenantId
        ).executeAsOneOrNull()

        assertNull(storedVehicle)
    }

    @Test
    fun shouldNotCreateOutboxOperationWhenVehicleInsertFails() = runTest {
        val existingVehicle = createVehicle()

        database.vehicleQueries.insertVehicle(
            id = existingVehicle.id,
            tenant_id = existingVehicle.tenantId,
            model = existingVehicle.model,
            plate = existingVehicle.plate,
            created_at = existingVehicle.createdAt,
            updated_at = existingVehicle.updatedAt
        )

        val operation = createOperation(
            operationId = "66666666-6666-6666-6666-666666666666"
        )

        val result = repository.insertVehicleWithOperation(
            vehicle = existingVehicle,
            operation = operation
        )

        assertIs<VehicleOutboxPersistenceResult.Failure>(result)

        val storedOperation = database.pendingOperationQueries
            .selectOperationById(
                operation_id = operation.operationId,
                tenant_id = operation.tenantId
            ).executeAsOneOrNull()

        assertNull(storedOperation)
    }
@Test
fun shouldRejectOperationFromAnotherTenant() = runTest {
    val vehicle = createVehicle()

    val operation = createOperation(
        tenantId = "33333333-3333-3333-3333-333333333333"
    )

    assertRejectedWithoutPersistence(vehicle, operation)
}

@Test
fun shouldRejectOperationWithDifferentAggregateId() = runTest {
    val vehicle = createVehicle()

    val operation = createOperation(
        aggregateId = "44444444-4444-4444-4444-444444444444"
    )

    assertRejectedWithoutPersistence(vehicle, operation)
}

@Test
fun shouldRejectOperationWithDifferentAggregateType() = runTest {
    val vehicle = createVehicle()

    val operation = createOperation().copy(
        aggregateType = AggregateType.TRIP
    )

    assertRejectedWithoutPersistence(vehicle, operation)
}

@Test
fun shouldRejectOperationWithDifferentOperationType() = runTest {
    val vehicle = createVehicle()

    val operation = createOperation().copy(
        operationType = OperationType.UPDATE
    )

    assertRejectedWithoutPersistence(vehicle, operation)
}
}

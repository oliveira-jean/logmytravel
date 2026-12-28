
package com.logmytravel.data.local

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.logmytravel.database.LogMyTravelDatabase
import com.logmytravel.domain.model.AggregateType
import com.logmytravel.domain.model.OperationStatus
import com.logmytravel.domain.model.OperationType
import com.logmytravel.domain.model.PendingOperation
import com.logmytravel.domain.repository.PendingOperationPersistenceResult
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class SqlDelightPendingOperationRepositoryTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: LogMyTravelDatabase
    private lateinit var repository: SqlDelightPendingOperationRepository

    @BeforeTest
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)

        LogMyTravelDatabase.Schema.create(driver).value

        database = LogMyTravelDatabase(driver)
        repository = SqlDelightPendingOperationRepository(database)
    }

    @AfterTest
    fun teardown() {
        driver.close()
    }

    private fun createOperation(
        operationId: String,
        tenantId: String,
        status: OperationStatus = OperationStatus.PENDING,
        retryCount: Int = 0,
        lastAttemptAt: Long? = null,
        lastError: String? = null
    ) = PendingOperation(
        operationId = operationId,
        tenantId = tenantId,
        aggregateType = AggregateType.VEHICLE,
        aggregateId = "44444444-4444-4444-4444-444444444444",
        operationType = OperationType.CREATE,
        payload = """{"model":"Toyota Corolla","plate":"ABC1D23"}""",
        createdAt = 1000L,
        status = status,
        retryCount = retryCount,
        lastAttemptAt = lastAttemptAt,
        lastError = lastError
    )

    @Test
    fun shouldInsertAndFindOperation() = runTest {
        val operation = createOperation(
            operationId = "11111111-1111-1111-1111-111111111111",
            tenantId = "22222222-2222-2222-2222-222222222222"
        )

        val insertResult = repository.insert(operation)

        assertEquals(
            PendingOperationPersistenceResult.Success,
            insertResult
        )

        val result = repository.findById(
            operation.operationId,
            operation.tenantId
        )

        assertEquals(operation, result)
    }

    @Test
    fun shouldReturnNullWhenOperationDoesNotExist() = runTest {
        val result = repository.findById(
            operationId = "11111111-1111-1111-1111-111111111111",
            tenantId = "22222222-2222-2222-2222-222222222222"
        )

        assertNull(result)
    }

    @Test
    fun shouldNotExposeOperationToAnotherTenant() = runTest {
        val operation = createOperation(
            operationId = "11111111-1111-1111-1111-111111111111",
            tenantId = "22222222-2222-2222-2222-222222222222"
        )

        repository.insert(operation)

        val result = repository.findById(
            operationId = operation.operationId,
            tenantId = "33333333-3333-3333-3333-333333333333"
        )

        assertNull(result)
    }

    @Test
    fun shouldFindPendingOperationsByTenant() = runTest {
        val pending = createOperation(
            operationId = "11111111-1111-1111-1111-111111111111",
            tenantId = "22222222-2222-2222-2222-222222222222"
        )

        val failed = createOperation(
            operationId = "55555555-5555-5555-5555-555555555555",
            tenantId = pending.tenantId,
            status = OperationStatus.FAILED,
            retryCount = 1,
            lastAttemptAt = 2000L,
            lastError = "Network unavailable"
        )

        val acknowledged = createOperation(
            operationId = "66666666-6666-6666-6666-666666666666",
            tenantId = pending.tenantId,
            status = OperationStatus.ACKNOWLEDGED,
            retryCount = 1,
            lastAttemptAt = 2000L
        )

        repository.insert(pending)
        repository.insert(failed)
        repository.insert(acknowledged)

        val result = repository.findPendingByTenant(
            tenantId = pending.tenantId,
            limit = 10L
        )

        assertEquals(2, result.size)
        assertTrue(result.any { it.operationId == pending.operationId })
        assertTrue(result.any { it.operationId == failed.operationId })
    }

    @Test
    fun shouldUpdateOperationState() = runTest {
        val operation = createOperation(
            operationId = "11111111-1111-1111-1111-111111111111",
            tenantId = "22222222-2222-2222-2222-222222222222"
        )

        repository.insert(operation)

        val processing = operation.copy(
            status = OperationStatus.PROCESSING,
            retryCount = 1,
            lastAttemptAt = 2000L
        )

        val result = repository.updateState(
            operation = processing,
            expectedStatus = OperationStatus.PENDING
        )

        assertEquals(
            PendingOperationPersistenceResult.Success,
            result
        )

        assertEquals(
            processing,
            repository.findById(operation.operationId, operation.tenantId)
        )
    }

    @Test
    fun shouldReturnStateConflictWhenExpectedStatusDoesNotMatch() = runTest {
        val operation = createOperation(
            operationId = "11111111-1111-1111-1111-111111111111",
            tenantId = "22222222-2222-2222-2222-222222222222"
        )

        repository.insert(operation)

        val processing = operation.copy(
            status = OperationStatus.PROCESSING,
            retryCount = 1,
            lastAttemptAt = 2000L
        )

        val result = repository.updateState(
            operation = processing,
            expectedStatus = OperationStatus.FAILED
        )

        assertEquals(
            PendingOperationPersistenceResult.StateConflict,
            result
        )

        assertEquals(
            operation,
            repository.findById(operation.operationId, operation.tenantId)
        )
    }

    @Test
    fun shouldDeleteAcknowledgedOperation() = runTest {
        val operation = createOperation(
            operationId = "11111111-1111-1111-1111-111111111111",
            tenantId = "22222222-2222-2222-2222-222222222222",
            status = OperationStatus.ACKNOWLEDGED,
            retryCount = 1,
            lastAttemptAt = 2000L
        )

        repository.insert(operation)

        val result = repository.deleteAcknowledged(
            operationId = operation.operationId,
            tenantId = operation.tenantId
        )

        assertEquals(
            PendingOperationPersistenceResult.Success,
            result
        )

        assertNull(
            repository.findById(operation.operationId, operation.tenantId)
        )
    }
}

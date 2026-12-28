
package com.logmytravel.domain.service

import com.logmytravel.domain.factory.PendingOperationFactory
import com.logmytravel.domain.model.AggregateType
import com.logmytravel.domain.model.OperationStatus
import com.logmytravel.domain.model.OperationType
import com.logmytravel.domain.model.PendingOperation
import com.logmytravel.domain.model.PendingOperationCreationResult
import com.logmytravel.domain.model.PendingOperationLifecycleError
import com.logmytravel.domain.model.PendingOperationLifecycleResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class PendingOperationLifecycleTest {

    private val operationId =
        "11111111-1111-4111-8111-111111111111"

    private val tenantId =
        "22222222-2222-4222-8222-222222222222"

    private val aggregateId =
        "33333333-3333-4333-8333-333333333333"

    private fun createOperation(
        status: OperationStatus = OperationStatus.PENDING,
        retryCount: Int = 0,
        lastAttemptAt: Long? = null,
        lastError: String? = null
    ): PendingOperation {
        val result = PendingOperationFactory.create(
            operationId = operationId,
            tenantId = tenantId,
            aggregateType = AggregateType.VEHICLE,
            aggregateId = aggregateId,
            operationType = OperationType.CREATE,
            payload = """{"model":"Toyota Corolla"}""",
            createdAt = 1000L,
            status = status,
            retryCount = retryCount,
            lastAttemptAt = lastAttemptAt,
            lastError = lastError
        )

        return assertIs<PendingOperationCreationResult.Success>(
            result
        ).operation
    }

    @Test
    fun shouldStartProcessing() {
        val operation = createOperation()

        val result = PendingOperationLifecycle.startProcessing(
            operation,
            timestamp = 2000L
        )

        val success = assertIs<
            PendingOperationLifecycleResult.Success
        >(result)

        assertEquals(OperationStatus.PROCESSING, success.operation.status)
        assertEquals(1, success.operation.retryCount)
        assertEquals(2000L, success.operation.lastAttemptAt)
        assertEquals(null, success.operation.lastError)
    }

    @Test
    fun shouldNotStartAlreadyProcessingOperation() {
        val operation = createOperation(
            status = OperationStatus.PROCESSING,
            retryCount = 1,
            lastAttemptAt = 1500L
        )

        val result = PendingOperationLifecycle.startProcessing(
            operation,
            timestamp = 2000L
        )

        val failure = assertIs<
            PendingOperationLifecycleResult.Failure
        >(result)

        assertEquals(
            PendingOperationLifecycleError.OPERATION_ALREADY_PROCESSING,
            failure.error
        )
    }

    @Test
    fun shouldNotStartAcknowledgedOperation() {
        val operation = createOperation(
            status = OperationStatus.ACKNOWLEDGED,
            retryCount = 1,
            lastAttemptAt = 1500L
        )

        val result = PendingOperationLifecycle.startProcessing(
            operation,
            timestamp = 2000L
        )

        val failure = assertIs<
            PendingOperationLifecycleResult.Failure
        >(result)

        assertEquals(
            PendingOperationLifecycleError.OPERATION_ALREADY_ACKNOWLEDGED,
            failure.error
        )
    }

    @Test
    fun shouldRejectTimestampBeforeCreation() {
        val operation = createOperation()

        val result = PendingOperationLifecycle.startProcessing(
            operation,
            timestamp = 500L
        )

        val failure = assertIs<
            PendingOperationLifecycleResult.Failure
        >(result)

        assertEquals(
            PendingOperationLifecycleError.TIMESTAMP_BEFORE_CREATION,
            failure.error
        )
    }

    @Test
    fun shouldAcknowledgeProcessingOperation() {
        val operation = createOperation(
            status = OperationStatus.PROCESSING,
            retryCount = 1,
            lastAttemptAt = 2000L
        )

        val result = PendingOperationLifecycle.acknowledge(
            operation,
            timestamp = 3000L
        )

        val success = assertIs<
            PendingOperationLifecycleResult.Success
        >(result)

        assertEquals(
            OperationStatus.ACKNOWLEDGED,
            success.operation.status
        )
    }

    @Test
    fun shouldNotAcknowledgePendingOperation() {
        val operation = createOperation()

        val result = PendingOperationLifecycle.acknowledge(
            operation,
            timestamp = 2000L
        )

        val failure = assertIs<
            PendingOperationLifecycleResult.Failure
        >(result)

        assertEquals(
            PendingOperationLifecycleError.OPERATION_NOT_PROCESSING,
            failure.error
        )
    }

    @Test
    fun shouldFailProcessingOperation() {
        val operation = createOperation(
            status = OperationStatus.PROCESSING,
            retryCount = 1,
            lastAttemptAt = 2000L
        )

        val result = PendingOperationLifecycle.fail(
            operation,
            timestamp = 3000L,
            errorMessage = "Network unavailable"
        )

        val success = assertIs<
            PendingOperationLifecycleResult.Success
        >(result)

        assertEquals(OperationStatus.FAILED, success.operation.status)
        assertEquals("Network unavailable", success.operation.lastError)
    }

    @Test
    fun shouldRejectEmptyFailureMessage() {
        val operation = createOperation(
            status = OperationStatus.PROCESSING,
            retryCount = 1,
            lastAttemptAt = 2000L
        )

        val result = PendingOperationLifecycle.fail(
            operation,
            timestamp = 3000L,
            errorMessage = "   "
        )

        val failure = assertIs<
            PendingOperationLifecycleResult.Failure
        >(result)

        assertEquals(
            PendingOperationLifecycleError.INVALID_OPERATION_DATA,
            failure.error
        )
    }

    @Test
    fun shouldRetryFailedOperation() {
        val operation = createOperation(
            status = OperationStatus.FAILED,
            retryCount = 1,
            lastAttemptAt = 2000L,
            lastError = "Network unavailable"
        )

        val result = PendingOperationLifecycle.retry(operation)

        val success = assertIs<
            PendingOperationLifecycleResult.Success
        >(result)

        assertEquals(OperationStatus.PENDING, success.operation.status)
        assertEquals(null, success.operation.lastError)
        assertEquals(1, success.operation.retryCount)
        assertEquals(2000L, success.operation.lastAttemptAt)
    }

    @Test
    fun shouldNotRetryAcknowledgedOperation() {
        val operation = createOperation(
            status = OperationStatus.ACKNOWLEDGED,
            retryCount = 1,
            lastAttemptAt = 2000L
        )

        val result = PendingOperationLifecycle.retry(operation)

        val failure = assertIs<
            PendingOperationLifecycleResult.Failure
        >(result)

        assertEquals(
            PendingOperationLifecycleError.OPERATION_ALREADY_ACKNOWLEDGED,
            failure.error
        )
    }

    @Test
    fun shouldNotRetryPendingOperation() {
        val operation = createOperation()

        val result = PendingOperationLifecycle.retry(operation)

        val failure = assertIs<
            PendingOperationLifecycleResult.Failure
        >(result)

        assertEquals(
            PendingOperationLifecycleError.OPERATION_NOT_RETRYABLE,
            failure.error
        )
    }

    @Test
    fun shouldPreserveOriginalOperation() {
        val operation = createOperation()

        PendingOperationLifecycle.startProcessing(
            operation,
            timestamp = 2000L
        )

        assertEquals(OperationStatus.PENDING, operation.status)
        assertEquals(0, operation.retryCount)
        assertEquals(null, operation.lastAttemptAt)
    }

    @Test
    fun shouldRejectRegressiveAttemptTimestamp() {
        val operation = createOperation(
            status = OperationStatus.PROCESSING,
            retryCount = 2,
            lastAttemptAt = 3000L
        )

        val result = PendingOperationLifecycle.acknowledge(
            operation,
            timestamp = 2500L
        )

        val failure = assertIs<
            PendingOperationLifecycleResult.Failure
        >(result)

        assertEquals(
            PendingOperationLifecycleError.TIMESTAMP_BEFORE_LAST_ATTEMPT,
            failure.error
        )
    }
}

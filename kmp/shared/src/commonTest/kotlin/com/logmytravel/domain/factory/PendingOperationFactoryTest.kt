
package com.logmytravel.domain.factory

import com.logmytravel.domain.model.AggregateType
import com.logmytravel.domain.model.OperationStatus
import com.logmytravel.domain.model.OperationType
import com.logmytravel.domain.model.PendingOperationCreationResult
import com.logmytravel.domain.model.PendingOperationValidationError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PendingOperationFactoryTest {

    private val validOperationId =
        "11111111-1111-4111-8111-111111111111"

    private val validTenantId =
        "22222222-2222-4222-8222-222222222222"

    private val validAggregateId =
        "33333333-3333-4333-8333-333333333333"

    private fun createValidOperation() =
        PendingOperationFactory.create(
            operationId = validOperationId,
            tenantId = validTenantId,
            aggregateType = AggregateType.VEHICLE,
            aggregateId = validAggregateId,
            operationType = OperationType.CREATE,
            payload = """{"model":"Toyota Corolla"}""",
            createdAt = 1000L
        )

    @Test
    fun shouldCreateValidOperation() {
        val result = createValidOperation()

        val success = assertIs<
            PendingOperationCreationResult.Success
        >(result)

        assertEquals(validOperationId, success.operation.operationId)
        assertEquals(validTenantId, success.operation.tenantId)
        assertEquals(OperationStatus.PENDING, success.operation.status)
        assertEquals(0, success.operation.retryCount)
    }

    @Test
    fun shouldNormalizeUuidToLowercase() {
        val result = PendingOperationFactory.create(
            operationId = validOperationId.uppercase(),
            tenantId = validTenantId.uppercase(),
            aggregateType = AggregateType.TRIP,
            aggregateId = validAggregateId.uppercase(),
            operationType = OperationType.UPDATE,
            payload = """{"status":"COMPLETED"}""",
            createdAt = 1000L
        )

        val success = assertIs<
            PendingOperationCreationResult.Success
        >(result)

        assertEquals(validOperationId, success.operation.operationId)
        assertEquals(validTenantId, success.operation.tenantId)
        assertEquals(validAggregateId, success.operation.aggregateId)
    }

    @Test
    fun shouldRejectInvalidOperationId() {
        val result = PendingOperationFactory.create(
            operationId = "invalid-id",
            tenantId = validTenantId,
            aggregateType = AggregateType.VEHICLE,
            aggregateId = validAggregateId,
            operationType = OperationType.CREATE,
            payload = "{}",
            createdAt = 1000L
        )

        val failure = assertIs<
            PendingOperationCreationResult.Failure
        >(result)

        assertEquals(
            listOf(PendingOperationValidationError.INVALID_OPERATION_ID),
            failure.errors
        )
    }

    @Test
    fun shouldRejectInvalidTenantId() {
        val result = PendingOperationFactory.create(
            operationId = validOperationId,
            tenantId = "invalid-tenant",
            aggregateType = AggregateType.VEHICLE,
            aggregateId = validAggregateId,
            operationType = OperationType.CREATE,
            payload = "{}",
            createdAt = 1000L
        )

        val failure = assertIs<
            PendingOperationCreationResult.Failure
        >(result)

        assertEquals(
            listOf(PendingOperationValidationError.INVALID_TENANT_ID),
            failure.errors
        )
    }

    @Test
    fun shouldRejectEmptyPayload() {
        val result = PendingOperationFactory.create(
            operationId = validOperationId,
            tenantId = validTenantId,
            aggregateType = AggregateType.VEHICLE,
            aggregateId = validAggregateId,
            operationType = OperationType.CREATE,
            payload = "   ",
            createdAt = 1000L
        )

        val failure = assertIs<
            PendingOperationCreationResult.Failure
        >(result)

        assertEquals(
            listOf(PendingOperationValidationError.EMPTY_PAYLOAD),
            failure.errors
        )
    }

    @Test
    fun shouldRejectInvalidCreatedAt() {
        val result = PendingOperationFactory.create(
            operationId = validOperationId,
            tenantId = validTenantId,
            aggregateType = AggregateType.VEHICLE,
            aggregateId = validAggregateId,
            operationType = OperationType.CREATE,
            payload = "{}",
            createdAt = 0L
        )

        val failure = assertIs<
            PendingOperationCreationResult.Failure
        >(result)

        assertEquals(
            listOf(PendingOperationValidationError.INVALID_CREATED_AT),
            failure.errors
        )
    }

    @Test
    fun shouldRejectNegativeRetryCount() {
        val result = PendingOperationFactory.create(
            operationId = validOperationId,
            tenantId = validTenantId,
            aggregateType = AggregateType.VEHICLE,
            aggregateId = validAggregateId,
            operationType = OperationType.CREATE,
            payload = "{}",
            createdAt = 1000L,
            retryCount = -1
        )

        val failure = assertIs<
            PendingOperationCreationResult.Failure
        >(result)

        assertEquals(
            listOf(PendingOperationValidationError.INVALID_RETRY_COUNT),
            failure.errors
        )
    }

    @Test
    fun shouldRejectInvalidLastAttemptAt() {
        val result = PendingOperationFactory.create(
            operationId = validOperationId,
            tenantId = validTenantId,
            aggregateType = AggregateType.VEHICLE,
            aggregateId = validAggregateId,
            operationType = OperationType.CREATE,
            payload = "{}",
            createdAt = 1000L,
            lastAttemptAt = 0L
        )

        val failure = assertIs<
            PendingOperationCreationResult.Failure
        >(result)

        assertEquals(
            listOf(PendingOperationValidationError.INVALID_LAST_ATTEMPT_AT),
            failure.errors
        )
    }

    @Test
    fun shouldRejectEmptyLastError() {
        val result = PendingOperationFactory.create(
            operationId = validOperationId,
            tenantId = validTenantId,
            aggregateType = AggregateType.VEHICLE,
            aggregateId = validAggregateId,
            operationType = OperationType.CREATE,
            payload = "{}",
            createdAt = 1000L,
            lastError = "   "
        )

        val failure = assertIs<
            PendingOperationCreationResult.Failure
        >(result)

        assertEquals(
            listOf(PendingOperationValidationError.EMPTY_LAST_ERROR),
            failure.errors
        )
    }

    @Test
    fun shouldCollectMultipleValidationErrors() {
        val result = PendingOperationFactory.create(
            operationId = "invalid",
            tenantId = "invalid",
            aggregateType = AggregateType.VEHICLE,
            aggregateId = "invalid",
            operationType = OperationType.CREATE,
            payload = "",
            createdAt = 0L,
            retryCount = -1
        )

        val failure = assertIs<
            PendingOperationCreationResult.Failure
        >(result)

        assertEquals(6, failure.errors.size)
    }

    @Test
    fun shouldPreservePayloadAndOperationType() {
        val payload = """{"model":"Toyota Corolla","plate":"ABC1D23"}"""

        val result = PendingOperationFactory.create(
            operationId = validOperationId,
            tenantId = validTenantId,
            aggregateType = AggregateType.VEHICLE,
            aggregateId = validAggregateId,
            operationType = OperationType.UPDATE,
            payload = payload,
            createdAt = 1000L
        )

        val success = assertIs<
            PendingOperationCreationResult.Success
        >(result)

        assertEquals(payload, success.operation.payload)
        assertEquals(OperationType.UPDATE, success.operation.operationType)
    }


    @Test
    fun shouldRejectProcessingWithoutLastAttemptAt() {
        val result = PendingOperationFactory.create(
            operationId = validOperationId,
            tenantId = validTenantId,
            aggregateType = AggregateType.VEHICLE,
            aggregateId = validAggregateId,
            operationType = OperationType.CREATE,
            payload = "{}",
            createdAt = 1000L,
            status = OperationStatus.PROCESSING,
            retryCount = 1
        )

        val failure = assertIs<
            PendingOperationCreationResult.Failure
        >(result)

        assertEquals(
            listOf(
                PendingOperationValidationError.PROCESSING_WITHOUT_ATTEMPT
            ),
            failure.errors
        )
    }

    @Test
    fun shouldRejectProcessingWithZeroRetryCount() {
        val result = PendingOperationFactory.create(
            operationId = validOperationId,
            tenantId = validTenantId,
            aggregateType = AggregateType.VEHICLE,
            aggregateId = validAggregateId,
            operationType = OperationType.CREATE,
            payload = "{}",
            createdAt = 1000L,
            status = OperationStatus.PROCESSING,
            retryCount = 0,
            lastAttemptAt = 2000L
        )

        val failure = assertIs<
            PendingOperationCreationResult.Failure
        >(result)

        assertEquals(
            listOf(
                PendingOperationValidationError.PROCESSING_WITHOUT_RETRY_COUNT
            ),
            failure.errors
        )
    }

    @Test
    fun shouldRejectFailedWithoutLastError() {
        val result = PendingOperationFactory.create(
            operationId = validOperationId,
            tenantId = validTenantId,
            aggregateType = AggregateType.VEHICLE,
            aggregateId = validAggregateId,
            operationType = OperationType.CREATE,
            payload = "{}",
            createdAt = 1000L,
            status = OperationStatus.FAILED,
            retryCount = 1,
            lastAttemptAt = 2000L
        )

        val failure = assertIs<
            PendingOperationCreationResult.Failure
        >(result)

        assertEquals(
            listOf(
                PendingOperationValidationError.FAILED_WITHOUT_ERROR
            ),
            failure.errors
        )
    }

    @Test
    fun shouldRejectFailedWithoutLastAttemptAt() {
        val result = PendingOperationFactory.create(
            operationId = validOperationId,
            tenantId = validTenantId,
            aggregateType = AggregateType.VEHICLE,
            aggregateId = validAggregateId,
            operationType = OperationType.CREATE,
            payload = "{}",
            createdAt = 1000L,
            status = OperationStatus.FAILED,
            retryCount = 1,
            lastError = "Network unavailable"
        )

        val failure = assertIs<
            PendingOperationCreationResult.Failure
        >(result)

        assertEquals(
            listOf(
                PendingOperationValidationError.FAILED_WITHOUT_ATTEMPT
            ),
            failure.errors
        )
    }

    @Test
    fun shouldRejectAcknowledgedWithoutLastAttemptAt() {
        val result = PendingOperationFactory.create(
            operationId = validOperationId,
            tenantId = validTenantId,
            aggregateType = AggregateType.VEHICLE,
            aggregateId = validAggregateId,
            operationType = OperationType.CREATE,
            payload = "{}",
            createdAt = 1000L,
            status = OperationStatus.ACKNOWLEDGED,
            retryCount = 1
        )

        val failure = assertIs<
            PendingOperationCreationResult.Failure
        >(result)

        assertEquals(
            listOf(
                PendingOperationValidationError.ACKNOWLEDGED_WITHOUT_ATTEMPT
            ),
            failure.errors
        )
    }

    @Test
    fun shouldRejectAcknowledgedWithLastError() {
        val result = PendingOperationFactory.create(
            operationId = validOperationId,
            tenantId = validTenantId,
            aggregateType = AggregateType.VEHICLE,
            aggregateId = validAggregateId,
            operationType = OperationType.CREATE,
            payload = "{}",
            createdAt = 1000L,
            status = OperationStatus.ACKNOWLEDGED,
            retryCount = 1,
            lastAttemptAt = 2000L,
            lastError = "Unexpected error"
        )

        val failure = assertIs<
            PendingOperationCreationResult.Failure
        >(result)

        assertEquals(
            listOf(
                PendingOperationValidationError.ACKNOWLEDGED_WITH_ERROR
            ),
            failure.errors
        )
    }

    @Test
    fun shouldRejectPendingWithLastError() {
        val result = PendingOperationFactory.create(
            operationId = validOperationId,
            tenantId = validTenantId,
            aggregateType = AggregateType.VEHICLE,
            aggregateId = validAggregateId,
            operationType = OperationType.CREATE,
            payload = "{}",
            createdAt = 1000L,
            status = OperationStatus.PENDING,
            lastError = "Unexpected error"
        )

        val failure = assertIs<
            PendingOperationCreationResult.Failure
        >(result)

        assertEquals(
            listOf(
                PendingOperationValidationError.PENDING_WITH_ERROR
            ),
            failure.errors
        )
    }

    @Test
fun shouldRejectLastAttemptBeforeCreation() {
    val result = PendingOperationFactory.create(
        operationId = validOperationId,
        tenantId = validTenantId,
        aggregateType = AggregateType.VEHICLE,
        aggregateId = validAggregateId,
        operationType = OperationType.CREATE,
        payload = """{"model":"Corolla"}""",
        createdAt = 2000L,
        status = OperationStatus.PENDING,
        lastAttemptAt = 1000L
    )

    assertIs<PendingOperationCreationResult.Failure>(result)
    assertTrue(
        PendingOperationValidationError.LAST_ATTEMPT_BEFORE_CREATION
            in result.errors
    )
}

}

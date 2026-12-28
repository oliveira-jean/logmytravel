
package com.logmytravel.domain.model

import com.logmytravel.core.result.VehicleCreationResult
import com.logmytravel.core.result.VehicleValidationError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class VehicleFactoryTest {

    private val validId =
        "550e8400-e29b-41d4-a716-446655440000"

    private val validTenantId =
        "550e8400-e29b-41d4-a716-446655440001"

    @Test
    fun createsVehicleWithValidData() {
        val result = VehicleFactory.create(
            id = validId,
            tenantId = validTenantId,
            model = " Toyota Corolla ",
            plate = "abc-1234",
            createdAt = 1000L,
            updatedAt = 1000L
        )

        val success = assertIs<VehicleCreationResult.Success>(result)

        assertEquals("Toyota Corolla", success.vehicle.model)
        assertEquals("ABC1234", success.vehicle.plate)
        assertEquals(validId, success.vehicle.id)
    }

    @Test
    fun rejectsInvalidPlate() {
        val result = VehicleFactory.create(
            id = validId,
            tenantId = validTenantId,
            model = "Toyota Corolla",
            plate = "ABC-123",
            createdAt = 1000L,
            updatedAt = 1000L
        )

        val failure = assertIs<VehicleCreationResult.Failure>(result)

        kotlin.test.assertTrue(
            VehicleValidationError.INVALID_PLATE in failure.errors
        )
    }

    @Test
    fun rejectsInvalidUuid() {
        val result = VehicleFactory.create(
            id = "invalid-id",
            tenantId = validTenantId,
            model = "Toyota Corolla",
            plate = "ABC1234",
            createdAt = 1000L,
            updatedAt = 1000L
        )

        val failure = assertIs<VehicleCreationResult.Failure>(result)

        kotlin.test.assertTrue(
            VehicleValidationError.INVALID_ID in failure.errors
        )
    }

    @Test
    fun rejectsEmptyModel() {
        val result = VehicleFactory.create(
            id = validId,
            tenantId = validTenantId,
            model = "   ",
            plate = "ABC1234",
            createdAt = 1000L,
            updatedAt = 1000L
        )

        val failure = assertIs<VehicleCreationResult.Failure>(result)

        kotlin.test.assertTrue(
            VehicleValidationError.EMPTY_MODEL in failure.errors
        )
    }

    @Test
    fun rejectsUpdatedAtBeforeCreatedAt() {
        val result = VehicleFactory.create(
            id = validId,
            tenantId = validTenantId,
            model = "Toyota Corolla",
            plate = "ABC1234",
            createdAt = 2000L,
            updatedAt = 1000L
        )

        val failure = assertIs<VehicleCreationResult.Failure>(result)

        kotlin.test.assertTrue(
            VehicleValidationError.INVALID_UPDATED_AT in failure.errors
        )
    }
}

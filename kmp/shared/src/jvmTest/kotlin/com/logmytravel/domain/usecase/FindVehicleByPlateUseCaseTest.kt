package com.logmytravel.domain.usecase

import com.logmytravel.domain.model.Vehicle
import com.logmytravel.domain.repository.VehiclePersistenceResult
import com.logmytravel.domain.repository.VehicleRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

class FindVehicleByPlateUseCaseTest {

    private class FakeVehicleRepository : VehicleRepository {

        val vehicles = mutableListOf<Vehicle>()
        var requestedPlate: String? = null
        var requestedTenantId: String? = null

override fun observeAllByTenant(
    tenantId: String
): kotlinx.coroutines.flow.Flow<List<Vehicle>> {
    return kotlinx.coroutines.flow.flowOf(
        vehicles.filter { it.tenantId == tenantId }
    )
}

        override suspend fun findByPlate(
            plate: String,
            tenantId: String
        ): Vehicle? {
            requestedPlate = plate
            requestedTenantId = tenantId

            return vehicles.find {
                it.plate == plate && it.tenantId == tenantId
            }
        }

        override suspend fun findById(
            id: String,
            tenantId: String
        ): Vehicle? = null

        override suspend fun findAllByTenant(
            tenantId: String
        ): List<Vehicle> = vehicles.filter {
            it.tenantId == tenantId
        }

        override suspend fun insert(
            vehicle: Vehicle
        ): VehiclePersistenceResult =
            VehiclePersistenceResult.Success

        override suspend fun update(
            vehicle: Vehicle
        ): VehiclePersistenceResult =
            VehiclePersistenceResult.Success
    }

    private fun createVehicle() = Vehicle(
        id = "11111111-1111-1111-1111-111111111111",
        tenantId = "22222222-2222-2222-2222-222222222222",
        model = "Toyota Corolla",
        plate = "ABC1D23",
        createdAt = 1000L,
        updatedAt = 1000L
    )

    @Test
    fun shouldFindVehicleByNormalizedPlate() = runTest {
        val repository = FakeVehicleRepository()
        val vehicle = createVehicle()

        repository.vehicles.add(vehicle)

        val useCase = FindVehicleByPlateUseCase(repository)

        val result = useCase.execute(
            plate = "abc-1d23",
            tenantId = vehicle.tenantId
        )

        assertEquals(
            FindVehicleByPlateResult.Found(vehicle),
            result
        )

        assertEquals("ABC1D23", repository.requestedPlate)
        assertEquals(vehicle.tenantId, repository.requestedTenantId)
    }

    @Test
    fun shouldReturnNotFoundWhenVehicleDoesNotExist() = runTest {
        val repository = FakeVehicleRepository()
        val useCase = FindVehicleByPlateUseCase(repository)

        val result = useCase.execute(
            plate = "ABC1D23",
            tenantId = "22222222-2222-2222-2222-222222222222"
        )

        assertEquals(
            FindVehicleByPlateResult.NotFound,
            result
        )
    }

    @Test
    fun shouldReturnInvalidPlateForInvalidFormat() = runTest {
        val repository = FakeVehicleRepository()
        val useCase = FindVehicleByPlateUseCase(repository)

        val result = useCase.execute(
            plate = "ABC123",
            tenantId = "22222222-2222-2222-2222-222222222222"
        )

        assertEquals(
            FindVehicleByPlateResult.InvalidPlate,
            result
        )

        assertEquals(null, repository.requestedPlate)
    }

    @Test
    fun shouldRejectBlankTenantId() = runTest {
        val repository = FakeVehicleRepository()
        val useCase = FindVehicleByPlateUseCase(repository)

        assertFailsWith<IllegalArgumentException> {
            useCase.execute(
                plate = "ABC1D23",
                tenantId = ""
            )
        }
    }
}

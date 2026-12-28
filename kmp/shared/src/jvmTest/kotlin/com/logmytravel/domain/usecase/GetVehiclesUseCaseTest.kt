package com.logmytravel.domain.usecase

import com.logmytravel.domain.model.Vehicle
import com.logmytravel.domain.repository.VehiclePersistenceResult
import com.logmytravel.domain.repository.VehicleRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

class GetVehiclesUseCaseTest {

    private class FakeVehicleRepository : VehicleRepository {

        val vehicles = mutableListOf<Vehicle>()
        var requestedTenantId: String? = null

        override fun observeAllByTenant(
    tenantId: String
): kotlinx.coroutines.flow.Flow<List<Vehicle>> {
    return kotlinx.coroutines.flow.flowOf(
        vehicles.filter { it.tenantId == tenantId }
    )
}

        override suspend fun findAllByTenant(
            tenantId: String
        ): List<Vehicle> {
            requestedTenantId = tenantId

            return vehicles.filter {
                it.tenantId == tenantId
            }
        }

        override suspend fun findById(
            id: String,
            tenantId: String
        ): Vehicle? = null

        override suspend fun findByPlate(
            plate: String,
            tenantId: String
        ): Vehicle? = null

        override suspend fun insert(
            vehicle: Vehicle
        ): VehiclePersistenceResult =
            VehiclePersistenceResult.Success

        override suspend fun update(
            vehicle: Vehicle
        ): VehiclePersistenceResult =
            VehiclePersistenceResult.Success
    }

    @Test
    fun shouldReturnVehiclesFromRequestedTenant() = runTest {
        val repository = FakeVehicleRepository()

        repository.vehicles.addAll(
            listOf(
                Vehicle(
                    id = "11111111-1111-1111-1111-111111111111",
                    tenantId = "22222222-2222-2222-2222-222222222222",
                    model = "Toyota Corolla",
                    plate = "ABC1D23",
                    createdAt = 1000L,
                    updatedAt = 1000L
                ),
                Vehicle(
                    id = "33333333-3333-3333-3333-333333333333",
                    tenantId = "22222222-2222-2222-2222-222222222222",
                    model = "Honda Civic",
                    plate = "DEF2G34",
                    createdAt = 1000L,
                    updatedAt = 1000L
                )
            )
        )

        val useCase = GetVehiclesUseCase(repository)

        val result = useCase.execute(
            tenantId = "22222222-2222-2222-2222-222222222222"
        )

        assertEquals(2, result.size)
        assertEquals(
            "22222222-2222-2222-2222-222222222222",
            repository.requestedTenantId
        )
    }

    @Test
    fun shouldReturnEmptyListWhenTenantHasNoVehicles() = runTest {
        val repository = FakeVehicleRepository()
        val useCase = GetVehiclesUseCase(repository)

        val result = useCase.execute(
            tenantId = "22222222-2222-2222-2222-222222222222"
        )

        assertEquals(emptyList(), result)
    }

    @Test
    fun shouldRejectBlankTenantId() = runTest {
        val repository = FakeVehicleRepository()
        val useCase = GetVehiclesUseCase(repository)

        assertFailsWith<IllegalArgumentException> {
            useCase.execute("")
        }
    }
}

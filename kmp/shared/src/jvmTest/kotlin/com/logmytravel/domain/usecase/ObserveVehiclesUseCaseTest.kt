package com.logmytravel.domain.usecase

import com.logmytravel.domain.model.Vehicle
import com.logmytravel.domain.repository.VehiclePersistenceResult
import com.logmytravel.domain.repository.VehicleRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class ObserveVehiclesUseCaseTest {

    private class FakeVehicleRepository : VehicleRepository {

        val vehicles = mutableListOf<Vehicle>()
        var requestedTenantId: String? = null

        override fun observeAllByTenant(
            tenantId: String
        ): Flow<List<Vehicle>> {
            requestedTenantId = tenantId

            return flowOf(
                vehicles.filter { it.tenantId == tenantId }
            )
        }

        override suspend fun findById(
            id: String,
            tenantId: String
        ): Vehicle? = null

        override suspend fun findByPlate(
            plate: String,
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

    @Test
    fun shouldObserveVehiclesFromRequestedTenant() = runTest {
        val tenantId = "22222222-2222-2222-2222-222222222222"

        val vehicle = Vehicle(
            id = "11111111-1111-1111-1111-111111111111",
            tenantId = tenantId,
            model = "Toyota Corolla",
            plate = "ABC1D23",
            createdAt = 1000L,
            updatedAt = 1000L
        )

        val repository = FakeVehicleRepository()
        repository.vehicles.add(vehicle)

        val useCase = ObserveVehiclesUseCase(repository)

        val emissions = useCase(tenantId).toList()

        assertEquals(1, emissions.size)
        assertEquals(listOf(vehicle), emissions.first())
        assertEquals(tenantId, repository.requestedTenantId)
    }

    @Test
    fun shouldReturnEmptyListWhenTenantHasNoVehicles() = runTest {
        val repository = FakeVehicleRepository()
        val useCase = ObserveVehiclesUseCase(repository)

        val emissions = useCase(
            "22222222-2222-2222-2222-222222222222"
        ).toList()

        assertEquals(1, emissions.size)
        assertEquals(emptyList(), emissions.first())
    }

    @Test
    fun shouldRejectBlankTenantId() {
        val repository = FakeVehicleRepository()
        val useCase = ObserveVehiclesUseCase(repository)

        assertFailsWith<IllegalArgumentException> {
            useCase("")
        }
    }
}

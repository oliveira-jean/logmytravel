package com.logmytravel.presentation.vehicle

import com.logmytravel.domain.model.Vehicle
import com.logmytravel.domain.repository.VehicleRepository
import com.logmytravel.domain.repository.VehiclePersistenceResult
import com.logmytravel.domain.usecase.ObserveVehiclesUseCase
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain

@OptIn(ExperimentalCoroutinesApi::class)
class VehicleViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun teardown() {
        Dispatchers.resetMain()
    }

    private class FakeVehicleRepository : VehicleRepository {

        val vehiclesFlow = MutableStateFlow<List<Vehicle>>(emptyList())

        override fun observeAllByTenant(
            tenantId: String
        ): Flow<List<Vehicle>> {
            return vehiclesFlow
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
        ): List<Vehicle> = emptyList()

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
    fun shouldLoadVehiclesSuccessfully() = runTest(testDispatcher) {
        val repository = FakeVehicleRepository()
        val vehicle = createVehicle()

        repository.vehiclesFlow.value = listOf(vehicle)

        val viewModel = VehicleViewModel(
            observeVehiclesUseCase = ObserveVehiclesUseCase(repository),
            tenantId = vehicle.tenantId
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals(listOf(vehicle), state.vehicles)
        assertFalse(state.isEmpty)
    }

    @Test
    fun shouldShowEmptyStateWhenNoVehiclesExist() = runTest(testDispatcher) {
        val repository = FakeVehicleRepository()

        val viewModel = VehicleViewModel(
            observeVehiclesUseCase = ObserveVehiclesUseCase(repository),
            tenantId = "22222222-2222-2222-2222-222222222222"
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertFalse(state.isLoading)
        assertTrue(state.isEmpty)
        assertEquals(emptyList(), state.vehicles)
        assertNull(state.error)
    }

    @Test
    fun shouldUpdateStateWhenVehiclesChange() = runTest(testDispatcher) {
        val repository = FakeVehicleRepository()

        val viewModel = VehicleViewModel(
            observeVehiclesUseCase = ObserveVehiclesUseCase(repository),
            tenantId = "22222222-2222-2222-2222-222222222222"
        )

        advanceUntilIdle()

        val vehicle = createVehicle()

        repository.vehiclesFlow.value = listOf(vehicle)

        advanceUntilIdle()

        assertEquals(
            listOf(vehicle),
            viewModel.uiState.value.vehicles
        )

        assertFalse(viewModel.uiState.value.isLoading)
    }
}

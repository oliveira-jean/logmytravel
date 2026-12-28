
package com.logmytravel.data.local

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.logmytravel.database.LogMyTravelDatabase
import com.logmytravel.domain.model.Vehicle
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import com.logmytravel.domain.repository.VehiclePersistenceResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SqlDelightVehicleRepositoryTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: LogMyTravelDatabase
    private lateinit var repository: SqlDelightVehicleRepository

    @BeforeTest
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)

        LogMyTravelDatabase.Schema.create(driver).value

        database = LogMyTravelDatabase(driver)
        repository = SqlDelightVehicleRepository(
    database = database,
    queryDispatcher = Dispatchers.Unconfined
)
    }

    @AfterTest
    fun teardown() {
        driver.close()
    }

    private fun createVehicle(
        id: String,
        tenantId: String,
        model: String = "Toyota Corolla",
        plate: String = "ABC1D23"
    ) = Vehicle(
        id = id,
        tenantId = tenantId,
        model = model,
        plate = plate,
        createdAt = 1000L,
        updatedAt = 1000L
    )

    @Test
    fun shouldInsertAndFindVehicle() = runTest {
        val vehicle = createVehicle(
            id = "11111111-1111-1111-1111-111111111111",
            tenantId = "22222222-2222-2222-2222-222222222222"
        )

        val insertResult = repository.insert(vehicle)

assertEquals(
    VehiclePersistenceResult.Success,
    insertResult
)

        val result = repository.findById(
            vehicle.id,
            vehicle.tenantId
        )

        assertNotNull(result)
        assertEquals(vehicle, result)
    }

    @Test
    fun shouldReturnNullWhenVehicleDoesNotExist() = runTest {
        val result = repository.findById(
            id = "11111111-1111-1111-1111-111111111111",
            tenantId = "22222222-2222-2222-2222-222222222222"
        )

        assertNull(result)
    }

    @Test
    fun shouldNotExposeVehicleToAnotherTenant() = runTest {
        val vehicle = createVehicle(
            id = "11111111-1111-1111-1111-111111111111",
            tenantId = "22222222-2222-2222-2222-222222222222"
        )

        repository.insert(vehicle)

        val result = repository.findById(
            id = vehicle.id,
            tenantId = "33333333-3333-3333-3333-333333333333"
        )

        assertNull(result)
    }

    @Test
fun shouldUpdateVehicle() = runTest {
    val vehicle = createVehicle(
        id = "11111111-1111-1111-1111-111111111111",
        tenantId = "22222222-2222-2222-2222-222222222222"
    )

    // Insere o veículo inicialmente.
    val insertResult = repository.insert(vehicle)

    assertEquals(
        VehiclePersistenceResult.Success,
        insertResult
    )

    // Prepara os novos dados.
    val updatedVehicle = vehicle.copy(
        model = "Toyota Corolla Cross",
        plate = "DEF2G34",
        updatedAt = 2000L
    )

    // Executa a atualização.
    val updateResult = repository.update(updatedVehicle)

    assertEquals(
        VehiclePersistenceResult.Success,
        updateResult
    )

    // Confirma a persistência.
    val result = repository.findById(
        vehicle.id,
        vehicle.tenantId
    )

    assertNotNull(result)
    assertEquals(updatedVehicle, result)
}

@Test
fun shouldReturnNotFoundWhenUpdatingNonexistentVehicle() = runTest {
    val vehicle = createVehicle(
        id = "11111111-1111-1111-1111-111111111111",
        tenantId = "22222222-2222-2222-2222-222222222222"
    )

    val result = repository.update(vehicle)

    assertEquals(
        VehiclePersistenceResult.NotFound,
        result
    )
}

@Test
fun shouldNotUpdateVehicleFromAnotherTenant() = runTest {
    val vehicle = createVehicle(
        id = "11111111-1111-1111-1111-111111111111",
        tenantId = "22222222-2222-2222-2222-222222222222"
    )

    repository.insert(vehicle)

    val unauthorizedUpdate = vehicle.copy(
        tenantId = "33333333-3333-3333-3333-333333333333",
        model = "Vehicle modified by another tenant",
        updatedAt = 2000L
    )

    val result = repository.update(unauthorizedUpdate)

    assertEquals(
        VehiclePersistenceResult.NotFound,
        result
    )

    val original = repository.findById(
        vehicle.id,
        vehicle.tenantId
    )

    assertEquals(vehicle, original)
}

@Test
fun shouldReturnFailureWhenInsertingDuplicateId() = runTest {
    val vehicle = createVehicle(
        id = "11111111-1111-1111-1111-111111111111",
        tenantId = "22222222-2222-2222-2222-222222222222"
    )

    val firstResult = repository.insert(vehicle)

    assertEquals(
        VehiclePersistenceResult.Success,
        firstResult
    )

    // Mesmo UUID, mas outro tenant.
    val duplicateVehicle = vehicle.copy(
        tenantId = "33333333-3333-3333-3333-333333333333",
        model = "Honda Civic",
        plate = "DEF2G34"
    )

    val secondResult = repository.insert(duplicateVehicle)

    assertEquals(
        VehiclePersistenceResult.Failure::class,
        secondResult::class
    )

    // Confirma que o registro original não foi alterado.
    val original = repository.findById(
        vehicle.id,
        vehicle.tenantId
    )

    assertEquals(vehicle, original)
}

@Test
fun shouldRejectDuplicatePlateWithinSameTenant() = runTest {
    val firstVehicle = createVehicle(
        id = "11111111-1111-1111-1111-111111111111",
        tenantId = "22222222-2222-2222-2222-222222222222",
        plate = "ABC1D23"
    )

    val secondVehicle = createVehicle(
        id = "33333333-3333-3333-3333-333333333333",
        tenantId = firstVehicle.tenantId,
        model = "Honda Civic",
        plate = "ABC1D23"
    )

    val firstResult = repository.insert(firstVehicle)

    assertEquals(
        VehiclePersistenceResult.Success,
        firstResult
    )

    val secondResult = repository.insert(secondVehicle)

    assertEquals(
        VehiclePersistenceResult.Failure::class,
        secondResult::class
    )

    // O primeiro veículo deve continuar intacto.
    val original = repository.findById(
        firstVehicle.id,
        firstVehicle.tenantId
    )

    assertEquals(firstVehicle, original)
}

@Test
fun shouldAllowSamePlateAcrossDifferentTenants() = runTest {
    val firstVehicle = createVehicle(
        id = "11111111-1111-1111-1111-111111111111",
        tenantId = "22222222-2222-2222-2222-222222222222",
        plate = "ABC1D23"
    )

    val secondVehicle = createVehicle(
        id = "33333333-3333-3333-3333-333333333333",
        tenantId = "44444444-4444-4444-4444-444444444444",
        model = "Honda Civic",
        plate = "ABC1D23"
    )

    val firstResult = repository.insert(firstVehicle)
    val secondResult = repository.insert(secondVehicle)

    assertEquals(
        VehiclePersistenceResult.Success,
        firstResult
    )

    assertEquals(
        VehiclePersistenceResult.Success,
        secondResult
    )

    // Cada tenant deve encontrar somente seu próprio registro.
    assertEquals(
        firstVehicle,
        repository.findById(firstVehicle.id, firstVehicle.tenantId)
    )

    assertEquals(
        secondVehicle,
        repository.findById(secondVehicle.id, secondVehicle.tenantId)
    )
}

@Test
fun shouldFindVehicleByPlateWithinTenant() = runTest {
    val vehicle = createVehicle(
        id = "11111111-1111-1111-1111-111111111111",
        tenantId = "22222222-2222-2222-2222-222222222222",
        plate = "ABC1D23"
    )

    repository.insert(vehicle)

    val result = repository.findByPlate(
        plate = "ABC1D23",
        tenantId = vehicle.tenantId
    )

    assertEquals(vehicle, result)
}

@Test
fun shouldNotFindVehiclePlateFromAnotherTenant() = runTest {
    val vehicle = createVehicle(
        id = "11111111-1111-1111-1111-111111111111",
        tenantId = "22222222-2222-2222-2222-222222222222",
        plate = "ABC1D23"
    )

    repository.insert(vehicle)

    val result = repository.findByPlate(
        plate = "ABC1D23",
        tenantId = "33333333-3333-3333-3333-333333333333"
    )

    assertNull(result)
}
@Test
fun shouldObserveVehicleChanges() = runTest {
    val tenantId = "22222222-2222-2222-2222-222222222222"

    val emissions = mutableListOf<List<Vehicle>>()

    // Inicia a coleta antes de inserir o veículo.
    val job = backgroundScope.launch(
        UnconfinedTestDispatcher(testScheduler)
    ) {
        repository.observeAllByTenant(tenantId)
            .take(2)
            .toList(emissions)
    }

    runCurrent()

    // Primeira emissão: banco vazio.
    assertEquals(1, emissions.size)
    assertEquals(emptyList(), emissions[0])

    val vehicle = createVehicle(
        id = "11111111-1111-1111-1111-111111111111",
        tenantId = tenantId
    )

    repository.insert(vehicle)

    runCurrent()

    // Segunda emissão: veículo inserido.
    assertEquals(2, emissions.size)
    assertEquals(listOf(vehicle), emissions[1])

    job.join()
}

@Test
fun shouldObserveOnlyVehiclesFromRequestedTenant() = runTest {
    val firstTenant = "22222222-2222-2222-2222-222222222222"
    val secondTenant = "33333333-3333-3333-3333-333333333333"

    val firstVehicle = createVehicle(
        id = "11111111-1111-1111-1111-111111111111",
        tenantId = firstTenant
    )

    val secondVehicle = createVehicle(
        id = "44444444-4444-4444-4444-444444444444",
        tenantId = secondTenant,
        model = "Honda Civic",
        plate = "DEF2G34"
    )

    repository.insert(firstVehicle)
    repository.insert(secondVehicle)

    val result = repository.observeAllByTenant(firstTenant).first()

    assertEquals(listOf(firstVehicle), result)
}


}

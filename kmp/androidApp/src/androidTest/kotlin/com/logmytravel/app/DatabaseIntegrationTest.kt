
package com.logmytravel.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.logmytravel.database.LogMyTravelDatabase
import com.logmytravel.data.local.SqlDelightVehicleRepository
import com.logmytravel.domain.model.Vehicle
import com.logmytravel.domain.repository.VehiclePersistenceResult
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseIntegrationTest {

    private lateinit var driver: AndroidSqliteDriver
    private lateinit var repository: SqlDelightVehicleRepository

    private val tenantA = "22222222-2222-2222-2222-222222222222"
    private val tenantB = "33333333-3333-3333-3333-333333333333"

    @Before
    fun setUp() {
        val context = InstrumentationRegistry
            .getInstrumentation()
            .targetContext

        driver = AndroidSqliteDriver(
            schema = LogMyTravelDatabase.Schema,
            context = context,
            name = null
        )

        val database = LogMyTravelDatabase(driver)
        repository = SqlDelightVehicleRepository(database)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    private fun createVehicle(
        id: String = "11111111-1111-1111-1111-111111111111",
        tenantId: String = tenantA,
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
    fun shouldInsertAndRetrieveVehicle() = runTest {
        val vehicle = createVehicle()

        val result = repository.insert(vehicle)

        assertEquals(VehiclePersistenceResult.Success, result)

        val retrieved = repository.findById(
            id = vehicle.id,
            tenantId = vehicle.tenantId
        )

        assertNotNull(retrieved)
        assertEquals(vehicle, retrieved)
    }

    @Test
    fun shouldNotRetrieveVehicleFromAnotherTenant() = runTest {
        val vehicle = createVehicle()
        repository.insert(vehicle)

        val retrieved = repository.findById(
            id = vehicle.id,
            tenantId = tenantB
        )

        assertNull(retrieved)
    }

    @Test
    fun shouldUpdateVehicle() = runTest {
        val vehicle = createVehicle()
        repository.insert(vehicle)

        val updatedVehicle = vehicle.copy(
            model = "Toyota Corolla Cross",
            plate = "DEF2G34",
            updatedAt = 2000L
        )

        val result = repository.update(updatedVehicle)

        assertEquals(VehiclePersistenceResult.Success, result)

        val retrieved = repository.findById(
            id = vehicle.id,
            tenantId = vehicle.tenantId
        )

        assertEquals(updatedVehicle, retrieved)
    }

    @Test
    fun shouldReturnNullForNonexistentVehicle() = runTest {
        val retrieved = repository.findById(
            id = "99999999-9999-9999-9999-999999999999",
            tenantId = tenantA
        )

        assertNull(retrieved)
    }

    @Test
    fun shouldReturnNotFoundWhenUpdatingNonexistentVehicle() = runTest {
        val vehicle = createVehicle()

        val result = repository.update(vehicle)

        assertEquals(VehiclePersistenceResult.NotFound, result)
    }

    @Test
    fun shouldNotUpdateVehicleFromAnotherTenant() = runTest {
        val vehicle = createVehicle()
        repository.insert(vehicle)

        val unauthorizedUpdate = vehicle.copy(
            tenantId = tenantB,
            model = "Unauthorized Model",
            updatedAt = 2000L
        )

        val result = repository.update(unauthorizedUpdate)

        assertEquals(VehiclePersistenceResult.NotFound, result)

        val original = repository.findById(
            id = vehicle.id,
            tenantId = tenantA
        )

        assertEquals(vehicle, original)
    }
}

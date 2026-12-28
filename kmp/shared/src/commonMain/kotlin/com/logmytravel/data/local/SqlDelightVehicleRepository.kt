package com.logmytravel.data.local

import com.logmytravel.database.LogMyTravelDatabase
import com.logmytravel.domain.model.Vehicle
import com.logmytravel.domain.repository.VehiclePersistenceError
import com.logmytravel.domain.repository.VehiclePersistenceResult
import com.logmytravel.domain.repository.VehicleRepository
import kotlinx.coroutines.CancellationException
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implementação multiplataforma de VehicleRepository usando SQLDelight.
 *
 * Não possui dependência de drivers ou APIs específicas de plataforma.
 */
class SqlDelightVehicleRepository(
    private val database: LogMyTravelDatabase,
    private val queryDispatcher: kotlinx.coroutines.CoroutineDispatcher =
        Dispatchers.Default
) : VehicleRepository {

    private val queries = database.vehicleQueries

    override suspend fun insert(
        vehicle: Vehicle
    ): VehiclePersistenceResult {
        return try {
            queries.insertVehicle(
                id = vehicle.id,
                tenant_id = vehicle.tenantId,
                model = vehicle.model,
                plate = vehicle.plate,
                created_at = vehicle.createdAt,
                updated_at = vehicle.updatedAt
            )

            VehiclePersistenceResult.Success

        } catch (exception: CancellationException) {
            throw exception

        } catch (exception: Exception) {
            VehiclePersistenceResult.Failure(
                VehiclePersistenceError.DATABASE_ERROR
            )
        }
    }

    override suspend fun findById(
        id: String,
        tenantId: String
    ): Vehicle? {
        return queries.selectById(
            id = id,
            tenant_id = tenantId
        ).executeAsOneOrNull()?.let(VehicleLocalMapper::toDomain)
    }

override suspend fun findByPlate(
    plate: String,
    tenantId: String
): Vehicle? {
    return queries.selectByPlate(
        tenant_id = tenantId,
        plate = plate
    ).executeAsOneOrNull()?.let(VehicleLocalMapper::toDomain)
}

    override suspend fun findAllByTenant(
        tenantId: String
    ): List<Vehicle> {
        return queries.selectAllForTenant(tenantId)
            .executeAsList()
            .map(VehicleLocalMapper::toDomain)
    }

    override fun observeAllByTenant(
    tenantId: String
): Flow<List<Vehicle>> {
    return queries.selectAllForTenant(tenantId)
        .asFlow()
        .mapToList(queryDispatcher)
        .map { vehicles ->
            vehicles.map(VehicleLocalMapper::toDomain)
        }
}

    override suspend fun update(
        vehicle: Vehicle
    ): VehiclePersistenceResult {
        return try {
            val affectedRows = queries.updateVehicle(
                model = vehicle.model,
                plate = vehicle.plate,
                updated_at = vehicle.updatedAt,
                id = vehicle.id,
                tenant_id = vehicle.tenantId
            ).value

            if (affectedRows > 0L) {
                VehiclePersistenceResult.Success
            } else {
                VehiclePersistenceResult.NotFound
            }

        } catch (exception: CancellationException) {
            throw exception

        } catch (exception: Exception) {
            VehiclePersistenceResult.Failure(
                VehiclePersistenceError.DATABASE_ERROR
            )
        }
    }
}

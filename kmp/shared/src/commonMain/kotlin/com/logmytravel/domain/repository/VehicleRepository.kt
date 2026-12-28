package com.logmytravel.domain.repository

import com.logmytravel.domain.model.Vehicle
import kotlinx.coroutines.flow.Flow

/**
 * Contrato de persistência de veículos.
 *
 * Não possui dependência de SQLDelight, SQLite ou plataforma.
 */
interface VehicleRepository {

    fun observeAllByTenant(tenantId: String): Flow<List<Vehicle>>

    suspend fun insert(
        vehicle: Vehicle
    ): VehiclePersistenceResult

    suspend fun findById(
        id: String,
        tenantId: String
    ): Vehicle?

suspend fun findByPlate(
    plate: String,
    tenantId: String
): Vehicle?

    suspend fun findAllByTenant(
        tenantId: String
    ): List<Vehicle>

    suspend fun update(
        vehicle: Vehicle
    ): VehiclePersistenceResult
}

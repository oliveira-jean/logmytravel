package com.logmytravel.domain.usecase

import com.logmytravel.domain.model.Vehicle
import com.logmytravel.domain.repository.VehicleRepository

/**
 * Recupera os veículos pertencentes a um tenant.
 *
 * Não depende da tecnologia de persistência.
 */
class GetVehiclesUseCase(
    private val vehicleRepository: VehicleRepository
) {

    suspend fun execute(
        tenantId: String
    ): List<Vehicle> {
        require(tenantId.isNotBlank()) {
            "Tenant ID cannot be blank."
        }

        return vehicleRepository.findAllByTenant(
            tenantId = tenantId
        )
    }
}

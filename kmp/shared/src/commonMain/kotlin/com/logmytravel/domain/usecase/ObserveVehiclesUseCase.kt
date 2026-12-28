package com.logmytravel.domain.usecase

import com.logmytravel.domain.model.Vehicle
import com.logmytravel.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow

/**
 * Observa continuamente os veículos de um tenant.
 *
 * As atualizações são emitidas pelo repositório
 * sempre que os dados locais sofrem alterações.
 */
class ObserveVehiclesUseCase(
    private val vehicleRepository: VehicleRepository
) {

    operator fun invoke(
        tenantId: String
    ): Flow<List<Vehicle>> {

        require(tenantId.isNotBlank()) {
            "Tenant ID cannot be blank."
        }

        return vehicleRepository.observeAllByTenant(tenantId)
    }
}

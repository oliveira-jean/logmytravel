package com.logmytravel.domain.usecase

import com.logmytravel.domain.repository.VehicleRepository
import com.logmytravel.domain.validation.VehiclePlateValidator

/**
 * Pesquisa um veículo pela placa dentro de um tenant.
 */
class FindVehicleByPlateUseCase(
    private val vehicleRepository: VehicleRepository
) {

    suspend fun execute(
        plate: String,
        tenantId: String
    ): FindVehicleByPlateResult {

        require(tenantId.isNotBlank()) {
            "Tenant ID cannot be blank."
        }

        val normalizedPlate = VehiclePlateValidator.normalize(plate)

        if (!VehiclePlateValidator.isValid(normalizedPlate)) {
            return FindVehicleByPlateResult.InvalidPlate
        }

        val vehicle = vehicleRepository.findByPlate(
            plate = normalizedPlate,
            tenantId = tenantId
        )

        return if (vehicle != null) {
            FindVehicleByPlateResult.Found(vehicle)
        } else {
            FindVehicleByPlateResult.NotFound
        }
    }
}

package com.logmytravel.domain.usecase

import com.logmytravel.domain.model.Vehicle

/**
 * Resultado da pesquisa de veículo por placa.
 */
sealed interface FindVehicleByPlateResult {

    data class Found(
        val vehicle: Vehicle
    ) : FindVehicleByPlateResult

    data object NotFound : FindVehicleByPlateResult

    data object InvalidPlate : FindVehicleByPlateResult
}

package com.logmytravel.presentation.vehicle

import com.logmytravel.domain.model.Vehicle

/**
 * Estado de apresentação da tela de veículos.
 */
data class VehicleUiState(
    val vehicles: List<Vehicle> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
) {
    val isEmpty: Boolean
        get() = !isLoading &&
            error == null &&
            vehicles.isEmpty()
}

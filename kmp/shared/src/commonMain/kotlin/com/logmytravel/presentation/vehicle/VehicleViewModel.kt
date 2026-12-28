package com.logmytravel.presentation.vehicle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logmytravel.domain.usecase.ObserveVehiclesUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel responsável pelo estado da tela de veículos.
 *
 * Observa as alterações locais através do ObserveVehiclesUseCase.
 */
class VehicleViewModel(
    private val observeVehiclesUseCase: ObserveVehiclesUseCase,
    private val tenantId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(VehicleUiState())

    val uiState: StateFlow<VehicleUiState> =
        _uiState.asStateFlow()

    init {
        observeVehicles()
    }

    private fun observeVehicles() {
        viewModelScope.launch {
            try {
                observeVehiclesUseCase(tenantId)
                    .collect { vehicles ->

                        _uiState.value = VehicleUiState(
                            vehicles = vehicles,
                            isLoading = false,
                            error = null
                        )
                    }

            } catch (exception: CancellationException) {
                // Nunca transformar cancelamento em erro de interface.
                throw exception

            } catch (exception: Exception) {
                _uiState.value = VehicleUiState(
                    vehicles = emptyList(),
                    isLoading = false,
                    error = exception.message
                        ?: "Não foi possível carregar os veículos."
                )
            }
        }
    }
}


package com.logmytravel.app

import com.logmytravel.core.identity.UserSession
import com.logmytravel.core.identity.UserSessionValidator
import com.logmytravel.core.identity.UserSessionValidationResult
import com.logmytravel.data.local.SqlDelightVehicleRepository
import com.logmytravel.database.LogMyTravelDatabase
import com.logmytravel.domain.usecase.ObserveVehiclesUseCase
import com.logmytravel.presentation.vehicle.VehicleViewModel
import com.logmytravel.data.local.SqlDelightAuthenticationSessionStore

/**
 * Composition Root compartilhado do LogMyTravel.
 *
 * Inicializa as dependências independentemente
 * da autenticação do usuário.
 */
class SharedAppContainer(
    database: LogMyTravelDatabase
) {

    val vehicleRepository =
        SqlDelightVehicleRepository(database)

        val authenticationSessionStore =
    SqlDelightAuthenticationSessionStore(database)

    val observeVehiclesUseCase =
        ObserveVehiclesUseCase(vehicleRepository)

    /**
     * Cria o ViewModel somente com uma sessão
     * estruturalmente válida.
     */
    fun createVehicleViewModel(
        session: UserSession
    ): VehicleViewModel {

        require(
            UserSessionValidator.validate(session) is
                UserSessionValidationResult.Valid
        ) {
            "Invalid user session."
        }

        return VehicleViewModel(
            observeVehiclesUseCase = observeVehiclesUseCase,
            tenantId = session.tenantId
        )
    }
}

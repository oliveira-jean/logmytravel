
package com.logmytravel.app

import android.content.Context
import com.logmytravel.core.identity.UserSession
import com.logmytravel.data.local.DatabaseDriverFactory
import com.logmytravel.domain.repository.VehicleRepository
import com.logmytravel.presentation.vehicle.VehicleViewModel

/**
 * Composition Root específico do Android.
 *
 * Inicializa o banco local e delega a construção
 * das dependências ao módulo compartilhado.
 */
class AppContainer(context: Context) {

    private val database = DatabaseDriverFactory(
        context.applicationContext
    ).create()

    private val sharedContainer = SharedAppContainer(database)

    val vehicleRepository: VehicleRepository =
        sharedContainer.vehicleRepository

    fun createVehicleViewModel(
        session: UserSession
    ): VehicleViewModel {
        return sharedContainer.createVehicleViewModel(session)
    }
}


package com.logmytravel.app

import android.app.Application

/**
 * Classe principal da aplicação Android.
 *
 * Centraliza a inicialização das dependências
 * compartilhadas durante o ciclo de vida do processo.
 */
class LogMyTravelApplication : Application() {

    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()

        appContainer = AppContainer(applicationContext)
    }
}

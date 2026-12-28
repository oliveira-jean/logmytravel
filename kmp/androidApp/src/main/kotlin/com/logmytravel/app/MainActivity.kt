
package com.logmytravel.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {

    private val appContainer: AppContainer
        get() = (application as LogMyTravelApplication).appContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Acessa as dependências inicializadas pela Application.
        val vehicleRepository = appContainer.vehicleRepository

        enableEdgeToEdge()

        setContent {
            App()
        }
    }
}

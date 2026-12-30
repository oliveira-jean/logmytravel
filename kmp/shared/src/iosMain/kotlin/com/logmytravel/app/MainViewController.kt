
package com.logmytravel.app

import androidx.compose.ui.window.ComposeUIViewController
import com.logmytravel.data.local.DatabaseDriverFactory
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.initialize

/**
 * Ponto de entrada da interface Compose no iOS.
 */
fun MainViewController() = run {

    // Inicializa o Firebase utilizando GoogleService-Info.plist.
    Firebase.initialize()

    // Inicializa o banco SQLite nativo.
    val database = DatabaseDriverFactory().create()

    // Inicializa as dependências compartilhadas.
    val sharedContainer = SharedAppContainer(database)

    // Entrega a interface ao SwiftUI.
    ComposeUIViewController {
        App()
    }
}

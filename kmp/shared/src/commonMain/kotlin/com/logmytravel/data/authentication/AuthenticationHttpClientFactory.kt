package com.logmytravel.data.authentication

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Configuração compartilhada do cliente HTTP de autenticação.
 *
 * O engine é fornecido externamente:
 * - OkHttp no Android;
 * - Darwin no iOS;
 * - CIO nos testes JVM.
 */
object AuthenticationHttpClientFactory {

    fun create(
        engine: io.ktor.client.engine.HttpClientEngine,
    ): HttpClient {
        return HttpClient(engine) {
            expectSuccess = false

            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                        isLenient = false
                        encodeDefaults = true
                        explicitNulls = false
                    }
                )
            }
        }
    }
}

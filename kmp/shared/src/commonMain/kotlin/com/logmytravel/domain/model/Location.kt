
package com.logmytravel.domain.model

/**
 * Representa uma localização informada em uma viagem.
 *
 * Coordenadas são opcionais porque o registro pode ser
 * realizado offline ou apenas com endereço textual.
 */
data class Location(
    val description: String,
    val city: String? = null,
    val state: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

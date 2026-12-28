
package com.logmytravel.domain.model

/**
 * Representa uma parada intermediária de uma viagem.
 *
 * A origem e o destino final pertencem à entidade Trip.
 */
data class Stop(
    val id: String,
    val tripId: String,
    val location: Location,
    val sequence: Int,
    val arrivedAt: Long? = null,
    val departedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)

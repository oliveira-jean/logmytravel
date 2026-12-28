
package com.logmytravel.domain.model

/**
 * Representa um veículo cadastrado no LogMyTravel.
 *
 * A entidade é independente de banco de dados, interface
 * gráfica e plataforma (Android/iOS).
 */
data class Vehicle(
    val id: String,
    val tenantId: String,
    val model: String,
    val plate: String,
    val createdAt: Long,
    val updatedAt: Long
)

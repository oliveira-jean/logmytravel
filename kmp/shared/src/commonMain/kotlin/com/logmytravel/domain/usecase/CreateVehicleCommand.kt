
package com.logmytravel.domain.usecase

/**
 * Dados necessários para solicitar a criação de um veículo.
 *
 * O tenantId será fornecido pelo contexto autenticado
 * da aplicação, nunca inferido pelo veículo.
 */
data class CreateVehicleCommand(
    val tenantId: String,
    val model: String,
    val plate: String
)

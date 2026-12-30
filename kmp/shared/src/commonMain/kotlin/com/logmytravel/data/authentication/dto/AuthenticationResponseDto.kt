package com.logmytravel.data.authentication.dto

import kotlinx.serialization.Serializable

/**
 * Resposta do backend contendo a sessão autorizada.
 *
 * Estes dados somente devem ser aceitos após validação
 * da resposta recebida pelo cliente.
 */
@Serializable
data class AuthenticationResponseDto(
    val userId: String,
    val tenantId: String,
    val accountType: String
)

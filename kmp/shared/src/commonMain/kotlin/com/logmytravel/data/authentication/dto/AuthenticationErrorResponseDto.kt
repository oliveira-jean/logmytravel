package com.logmytravel.data.authentication.dto

import kotlinx.serialization.Serializable

/**
 * Resposta padronizada de erro da API de autenticação.
 *
 * O código é independente da mensagem apresentada ao usuário.
 */
@Serializable
data class AuthenticationErrorResponseDto(
    val code: String,
    val message: String? = null
)

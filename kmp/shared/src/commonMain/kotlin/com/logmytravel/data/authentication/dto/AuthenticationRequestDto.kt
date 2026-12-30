package com.logmytravel.data.authentication.dto

import kotlinx.serialization.Serializable

/**
 * Requisição para autenticar uma identidade
 * e obter uma sessão autorizada no LogMyTravel.
 */
@Serializable
data class AuthenticationRequestDto(
    val idToken: String
)

package com.logmytravel.data.authentication.dto

import kotlinx.serialization.Serializable

/**
 * Requisição para solicitar a troca do tenant ativo.
 *
 * A autorização da troca é responsabilidade exclusiva
 * do backend.
 */
@Serializable
data class TenantSelectionRequestDto(
    val idToken: String,
    val tenantId: String
)


package com.logmytravel.domain.model

/**
 * Estados possíveis de uma viagem.
 */
enum class TripStatus {

    /**
     * Viagem planejada, ainda não iniciada.
     */
    DRAFT,

    /**
     * Viagem efetivamente iniciada.
     */
    IN_PROGRESS,

    /**
     * Viagem encerrada normalmente.
     */
    COMPLETED,

    /**
     * Viagem cancelada.
     */
    CANCELLED
}


package com.logmytravel.domain.model

/**
 * Tipos de eventos operacionais de uma parada.
 */
enum class StopEventType {
    ARRIVAL,
    DEPARTURE
}

/**
 * Registro imutável de um evento operacional.
 *
 * occurredAt: quando o evento realmente aconteceu.
 * recordedAt: quando o aplicativo registrou o evento localmente.
 *
 * Os horários são Unix Epoch em milissegundos (UTC).
 */
data class StopEvent(
    val eventId: String,
    val tripId: String,
    val stopId: String,
    val type: StopEventType,
    val occurredAt: Long,
    val recordedAt: Long
)


package com.logmytravel.core.result

import com.logmytravel.domain.model.Stop

/**
 * Resultado de uma operação no ciclo de vida de uma parada.
 */
sealed interface StopLifecycleResult {

    data class Success(
        val stop: Stop
    ) : StopLifecycleResult

    data class Failure(
        val error: StopLifecycleError
    ) : StopLifecycleResult
}

/**
 * Erros possíveis durante o registro de chegada e saída.
 */
enum class StopLifecycleError {

    // Integridade da parada
    INVALID_STOP_DATA,

    // Estado da parada
    ARRIVAL_ALREADY_REGISTERED,
    ARRIVAL_NOT_REGISTERED,
    DEPARTURE_ALREADY_REGISTERED,

    // Validação temporal
    INVALID_TIMESTAMP,
    TIMESTAMP_BEFORE_CREATION,
    TIMESTAMP_BEFORE_ARRIVAL
}

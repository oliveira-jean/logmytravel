
package com.logmytravel.core.result

import com.logmytravel.domain.model.Stop
import com.logmytravel.domain.model.StopEvent

/**
 * Resultado de uma operação de ciclo de vida
 * que também produz um evento operacional.
 */
sealed interface StopLifecycleEventResult {

    data class Success(
        val stop: Stop,
        val event: StopEvent
    ) : StopLifecycleEventResult

    data class Failure(
        val error: StopLifecycleError
    ) : StopLifecycleEventResult
}

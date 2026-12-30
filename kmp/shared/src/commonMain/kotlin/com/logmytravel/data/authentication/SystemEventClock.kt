package com.logmytravel.data.authentication

import com.logmytravel.domain.service.EventClock
import kotlin.time.Clock

/**
 * Relógio do sistema multiplataforma.
 *
 * Retorna o instante atual em Unix Epoch Milliseconds (UTC).
 */
class SystemEventClock : EventClock {

    override fun now(): Long {
        return Clock.System.now().toEpochMilliseconds()
    }
}

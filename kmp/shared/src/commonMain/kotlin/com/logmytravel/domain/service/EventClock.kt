
package com.logmytravel.domain.service

/**
 * Fornece o instante atual em Unix Epoch Milliseconds (UTC).
 *
 * A implementação concreta será independente da lógica de domínio.
 */
fun interface EventClock {

    fun now(): Long
}

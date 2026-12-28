
package com.logmytravel.domain.service

/**
 * Contrato para geração de identificadores únicos de eventos.
 *
 * A implementação será fornecida pela plataforma ou infraestrutura.
 */
fun interface EventIdGenerator {

    fun generate(): String
}


package com.logmytravel.domain.repository

/**
 * Executa operações locais dentro de uma única transação.
 *
 * Independente de SQLDelight, SQLite ou plataforma.
 *
 * O bloco é síncrono intencionalmente:
 * operações locais devem concluir antes do commit.
 */
interface LocalTransactionRunner {

    /**
     * Executa o bloco atomicamente.
     *
     * Se o bloco terminar normalmente, confirma a transação.
     * Se ocorrer uma exceção, a implementação deve fazer rollback
     * e propagar a exceção.
     */
    fun <T> transaction(
        block: () -> T
    ): T
}


package com.logmytravel.domain.repository

import com.logmytravel.domain.model.PendingOperation
import com.logmytravel.domain.model.OperationStatus

/**
 * Contrato de persistência das operações do Transactional Outbox.
 *
 * Independente de SQLDelight, SQLite ou plataforma.
 */
interface PendingOperationRepository {

    /**
     * Insere uma nova operação no Outbox.
     */
    suspend fun insert(
        operation: PendingOperation
    ): PendingOperationPersistenceResult

    /**
     * Busca uma operação pelo ID dentro do tenant informado.
     */
    suspend fun findById(
        operationId: String,
        tenantId: String
    ): PendingOperation?

    /**
     * Recupera operações aguardando sincronização.
     *
     * Inclui PENDING e FAILED.
     */
    suspend fun findPendingByTenant(
        tenantId: String,
        limit: Long
    ): List<PendingOperation>

    /**
     * Atualiza o estado da operação somente se o estado
     * atual corresponder ao expectedStatus informado.
     */
    suspend fun updateState(
        operation: PendingOperation,
        expectedStatus: OperationStatus
    ): PendingOperationPersistenceResult

    /**
     * Remove uma operação somente se estiver ACKNOWLEDGED.
     */
    suspend fun deleteAcknowledged(
        operationId: String,
        tenantId: String
    ): PendingOperationPersistenceResult
}

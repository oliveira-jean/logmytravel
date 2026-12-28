package com.logmytravel.domain.repository

/**
 * Resultado de operações de persistência de veículos.
 */
sealed interface VehiclePersistenceResult {

    /**
     * Operação concluída com sucesso.
     */
    data object Success : VehiclePersistenceResult

    /**
     * Veículo não encontrado no escopo do tenant informado.
     */
    data object NotFound : VehiclePersistenceResult

    /**
     * Falha de persistência identificada por código.
     */
    data class Failure(
        val error: VehiclePersistenceError
    ) : VehiclePersistenceResult
}

/**
 * Códigos de erros de persistência.
 *
 * Independentes da tecnologia de banco de dados.
 */
enum class VehiclePersistenceError {

    DUPLICATE_ID,

    CONSTRAINT_VIOLATION,

    DATABASE_ERROR
}

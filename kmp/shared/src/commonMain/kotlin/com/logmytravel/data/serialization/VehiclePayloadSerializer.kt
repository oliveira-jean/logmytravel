
package com.logmytravel.data.serialization

import com.logmytravel.domain.model.Vehicle
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Estrutura versionada do payload de sincronização de veículos.
 */
@Serializable
private data class VehiclePayloadEnvelope(
    val schemaVersion: Int,
    val entityType: String,
    val data: VehiclePayloadData
)

/**
 * Representação serializável do veículo.
 */
@Serializable
private data class VehiclePayloadData(
    val id: String,
    val tenantId: String,
    val model: String,
    val plate: String,
    val createdAt: Long,
    val updatedAt: Long
)

/**
 * Responsável pela serialização do veículo para a Outbox.
 */
object VehiclePayloadSerializer {

    private val json = Json {
        prettyPrint = false
        encodeDefaults = true
        explicitNulls = false
    }

    fun serialize(vehicle: Vehicle): String {

        val payload = VehiclePayloadEnvelope(
            schemaVersion = 1,
            entityType = "VEHICLE",
            data = VehiclePayloadData(
                id = vehicle.id,
                tenantId = vehicle.tenantId,
                model = vehicle.model,
                plate = vehicle.plate,
                createdAt = vehicle.createdAt,
                updatedAt = vehicle.updatedAt
            )
        )

        return json.encodeToString(payload)
    }
}

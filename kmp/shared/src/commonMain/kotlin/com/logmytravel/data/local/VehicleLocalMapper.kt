
package com.logmytravel.data.local

import com.logmytravel.database.Vehicle as DatabaseVehicle
import com.logmytravel.domain.model.Vehicle

/**
 * Conversões entre o modelo SQLDelight e o modelo de domínio.
 *
 * O domínio não depende dos tipos gerados pelo banco.
 */
internal object VehicleLocalMapper {

    fun toDomain(vehicle: DatabaseVehicle): Vehicle {
        return Vehicle(
            id = vehicle.id,
            tenantId = vehicle.tenant_id,
            model = vehicle.model,
            plate = vehicle.plate,
            createdAt = vehicle.created_at,
            updatedAt = vehicle.updated_at
        )
    }
}

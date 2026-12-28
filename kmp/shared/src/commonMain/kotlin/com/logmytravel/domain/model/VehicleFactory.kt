
package com.logmytravel.domain.model

import com.logmytravel.core.result.VehicleCreationResult
import com.logmytravel.core.result.VehicleValidationError
import com.logmytravel.domain.validation.VehiclePlateValidator

/**
 * Centraliza a criação validada de veículos.
 */
object VehicleFactory {

    private val uuidRegex = Regex(
        "^[0-9a-fA-F]{8}-" +
        "[0-9a-fA-F]{4}-" +
        "[0-9a-fA-F]{4}-" +
        "[0-9a-fA-F]{4}-" +
        "[0-9a-fA-F]{12}$"
    )

    fun create(
        id: String,
        tenantId: String,
        model: String,
        plate: String,
        createdAt: Long,
        updatedAt: Long
    ): VehicleCreationResult {

        val errors = mutableListOf<VehicleValidationError>()

        if (!uuidRegex.matches(id)) {
            errors.add(VehicleValidationError.INVALID_ID)
        }

        if (!uuidRegex.matches(tenantId)) {
            errors.add(VehicleValidationError.INVALID_TENANT_ID)
        }

        if (model.isBlank()) {
            errors.add(VehicleValidationError.EMPTY_MODEL)
        }

        if (!VehiclePlateValidator.isValid(plate)) {
            errors.add(VehicleValidationError.INVALID_PLATE)
        }

        if (createdAt <= 0L) {
            errors.add(VehicleValidationError.INVALID_CREATED_AT)
        }

        if (updatedAt < createdAt) {
            errors.add(VehicleValidationError.INVALID_UPDATED_AT)
        }

        if (errors.isNotEmpty()) {
            return VehicleCreationResult.Failure(errors)
        }

        val vehicle = Vehicle(
            id = id.lowercase(),
            tenantId = tenantId.lowercase(),
            model = model.trim(),
            plate = VehiclePlateValidator.normalize(plate),
            createdAt = createdAt,
            updatedAt = updatedAt
        )

        return VehicleCreationResult.Success(vehicle)
    }
}

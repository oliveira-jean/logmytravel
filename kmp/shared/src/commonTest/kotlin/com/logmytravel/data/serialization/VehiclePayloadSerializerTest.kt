
package com.logmytravel.data.serialization

import com.logmytravel.domain.model.Vehicle
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class VehiclePayloadSerializerTest {

    @Test
    fun shouldSerializeVehicleWithCorrectStructure() {

        val vehicle = Vehicle(
            id = "550e8400-e29b-41d4-a716-446655440000",
            tenantId = "550e8400-e29b-41d4-a716-446655440001",
            model = "Toyota Corolla",
            plate = "ABC1D23",
            createdAt = 1798300000000,
            updatedAt = 1798300000000
        )

        val payload = VehiclePayloadSerializer.serialize(vehicle)

        assertContains(payload, "\"schemaVersion\":1")
        assertContains(payload, "\"entityType\":\"VEHICLE\"")
        assertContains(payload, "\"model\":\"Toyota Corolla\"")
        assertContains(payload, "\"plate\":\"ABC1D23\"")
    }

    @Test
    fun shouldEscapeSpecialCharactersInModel() {

        val vehicle = Vehicle(
            id = "550e8400-e29b-41d4-a716-446655440000",
            tenantId = "550e8400-e29b-41d4-a716-446655440001",
            model = "Modelo \"Especial\" \\ Teste",
            plate = "ABC1D23",
            createdAt = 1798300000000,
            updatedAt = 1798300000000
        )

        val payload = VehiclePayloadSerializer.serialize(vehicle)

        assertContains(payload, "\\\"Especial\\\"")
        assertContains(payload, "\\\\ Teste")
    }

    @Test
    fun shouldPreserveUnicodeCharacters() {

        val vehicle = Vehicle(
            id = "550e8400-e29b-41d4-a716-446655440000",
            tenantId = "550e8400-e29b-41d4-a716-446655440001",
            model = "Veículo Elétrico – São Paulo",
            plate = "ABC1D23",
            createdAt = 1798300000000,
            updatedAt = 1798300000000
        )

        val payload = VehiclePayloadSerializer.serialize(vehicle)

        assertContains(payload, "Veículo Elétrico")
        assertContains(payload, "São Paulo")
    }

    @Test
    fun shouldPreserveVehicleIdentifiersAndTimestamps() {

        val vehicle = Vehicle(
            id = "550e8400-e29b-41d4-a716-446655440000",
            tenantId = "550e8400-e29b-41d4-a716-446655440001",
            model = "Honda Civic",
            plate = "ABC1D23",
            createdAt = 1798300000000,
            updatedAt = 1798300000000
        )

        val payload = VehiclePayloadSerializer.serialize(vehicle)

        assertContains(payload, vehicle.id)
        assertContains(payload, vehicle.tenantId)
        assertContains(payload, "\"createdAt\":1798300000000")
        assertContains(payload, "\"updatedAt\":1798300000000")
    }
}

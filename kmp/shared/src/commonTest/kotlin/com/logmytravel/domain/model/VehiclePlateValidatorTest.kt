
package com.logmytravel.domain.model

import com.logmytravel.domain.validation.VehiclePlateValidator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VehiclePlateValidatorTest {

    @Test
    fun acceptsOldBrazilianPlateFormat() {
        assertTrue(VehiclePlateValidator.isValid("ABC-1234"))
    }

    @Test
    fun acceptsMercosulPlateFormat() {
        assertTrue(VehiclePlateValidator.isValid("ABC1D23"))
    }

    @Test
    fun normalizesPlate() {
        assertEquals(
            "ABC1234",
            VehiclePlateValidator.normalize(" abc-1234 ")
        )
    }

    @Test
    fun rejectsInvalidPlate() {
        assertFalse(VehiclePlateValidator.isValid("AB-123"))
        assertFalse(VehiclePlateValidator.isValid("123-ABCD"))
        assertFalse(VehiclePlateValidator.isValid(""))
    }

    @Test
    fun acceptsLowercasePlate() {
        assertTrue(VehiclePlateValidator.isValid("abc1d23"))
    }
}

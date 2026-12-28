
package com.logmytravel.core.identity

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class UserSessionValidatorTest {

    @Test
    fun validSessionReturnsValid() {
        val session = UserSession(
            userId = "user-123",
            tenantId = "tenant-456",
            accountType = AccountType.INDIVIDUAL
        )

        val result = UserSessionValidator.validate(session)

        assertEquals(
            UserSessionValidationResult.Valid,
            result
        )
    }

    @Test
    fun emptyUserIdReturnsError() {
        val session = UserSession(
            userId = "",
            tenantId = "tenant-456",
            accountType = AccountType.INDIVIDUAL
        )

        val result = UserSessionValidator.validate(session)

        assertIs<UserSessionValidationResult.Invalid>(result)

        assertEquals(
            listOf(UserSessionValidationError.EMPTY_USER_ID),
            result.errors
        )
    }

    @Test
    fun emptyTenantIdReturnsError() {
        val session = UserSession(
            userId = "user-123",
            tenantId = "",
            accountType = AccountType.CORPORATE
        )

        val result = UserSessionValidator.validate(session)

        assertIs<UserSessionValidationResult.Invalid>(result)

        assertEquals(
            listOf(UserSessionValidationError.EMPTY_TENANT_ID),
            result.errors
        )
    }

    @Test
    fun bothEmptyIdsReturnBothErrors() {
        val session = UserSession(
            userId = "",
            tenantId = "",
            accountType = AccountType.INDIVIDUAL
        )

        val result = UserSessionValidator.validate(session)

        assertIs<UserSessionValidationResult.Invalid>(result)

        assertEquals(
            listOf(
                UserSessionValidationError.EMPTY_USER_ID,
                UserSessionValidationError.EMPTY_TENANT_ID
            ),
            result.errors
        )
    }
}


package com.logmytravel.core.identity

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class AuthenticationResultTest {

    @Test
    fun successPreservesSession() {
        val session = UserSession(
            userId = "user-123",
            tenantId = "tenant-456",
            accountType = AccountType.INDIVIDUAL
        )

        val result = AuthenticationResult.Success(session)

        assertIs<AuthenticationResult.Success>(result)
        assertEquals(session, result.session)
    }

    @Test
    fun failurePreservesError() {
        val result = AuthenticationResult.Failure(
            AuthenticationError.INVALID_CREDENTIALS
        )

        assertIs<AuthenticationResult.Failure>(result)

        assertEquals(
            AuthenticationError.INVALID_CREDENTIALS,
            result.error
        )
    }

    @Test
    fun networkErrorIsRepresentedCorrectly() {
        val result = AuthenticationResult.Failure(
            AuthenticationError.NETWORK_ERROR
        )

        assertIs<AuthenticationResult.Failure>(result)

        assertEquals(
            AuthenticationError.NETWORK_ERROR,
            result.error
        )
    }

    @Test
    fun tenantAccessDeniedIsRepresentedCorrectly() {
        val result = AuthenticationResult.Failure(
            AuthenticationError.TENANT_ACCESS_DENIED
        )

        assertIs<AuthenticationResult.Failure>(result)

        assertEquals(
            AuthenticationError.TENANT_ACCESS_DENIED,
            result.error
        )
    }
}

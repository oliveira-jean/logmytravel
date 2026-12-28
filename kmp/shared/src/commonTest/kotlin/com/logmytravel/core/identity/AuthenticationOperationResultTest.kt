
package com.logmytravel.core.identity

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class AuthenticationOperationResultTest {

    @Test
    fun successIsRepresentedCorrectly() {
        val result = AuthenticationOperationResult.Success

        assertIs<AuthenticationOperationResult.Success>(result)
    }

    @Test
    fun failurePreservesError() {
        val result = AuthenticationOperationResult.Failure(
            AuthenticationError.NETWORK_ERROR
        )

        assertIs<AuthenticationOperationResult.Failure>(result)

        assertEquals(
            AuthenticationError.NETWORK_ERROR,
            result.error
        )
    }

    @Test
    fun sessionExpiredIsRepresentedCorrectly() {
        val result = AuthenticationOperationResult.Failure(
            AuthenticationError.SESSION_EXPIRED
        )

        assertIs<AuthenticationOperationResult.Failure>(result)

        assertEquals(
            AuthenticationError.SESSION_EXPIRED,
            result.error
        )
    }
}

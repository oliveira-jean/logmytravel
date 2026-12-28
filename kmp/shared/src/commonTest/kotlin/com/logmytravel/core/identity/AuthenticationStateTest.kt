
package com.logmytravel.core.identity

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class AuthenticationStateTest {

    @Test
    fun restoringSessionStateIsAvailable() {
        val state = AuthenticationState.RestoringSession

        assertIs<AuthenticationState.RestoringSession>(state)
    }

    @Test
    fun unauthenticatedStateIsAvailable() {
        val state = AuthenticationState.Unauthenticated

        assertIs<AuthenticationState.Unauthenticated>(state)
    }

    @Test
    fun authenticatedStatePreservesSession() {
        val session = UserSession(
            userId = "user-123",
            tenantId = "tenant-456",
            accountType = AccountType.INDIVIDUAL
        )

        val state = AuthenticationState.Authenticated(session)

        assertIs<AuthenticationState.Authenticated>(state)
        assertEquals(session, state.session)
    }
}

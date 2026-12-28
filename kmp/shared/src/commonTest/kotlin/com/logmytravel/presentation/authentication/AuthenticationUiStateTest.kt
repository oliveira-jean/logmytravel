
package com.logmytravel.presentation.authentication

import com.logmytravel.core.identity.AccountType
import com.logmytravel.core.identity.UserSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AuthenticationUiStateTest {

    @Test
    fun initialStateIsLoading() {
        val state = AuthenticationUiState()

        assertTrue(state.isLoading)
        assertFalse(state.isAuthenticated)
        assertFalse(state.isUnauthenticated)
        assertEquals(null, state.session)
        assertEquals(null, state.error)
    }

    @Test
    fun authenticatedStateContainsSession() {
        val session = UserSession(
            userId = "user-123",
            tenantId = "tenant-456",
            accountType = AccountType.INDIVIDUAL
        )

        val state = AuthenticationUiState(
            session = session,
            isLoading = false
        )

        assertTrue(state.isAuthenticated)
        assertFalse(state.isUnauthenticated)
        assertEquals(session, state.session)
    }

    @Test
    fun unauthenticatedStateIsIdentifiedCorrectly() {
        val state = AuthenticationUiState(
            session = null,
            isLoading = false
        )

        assertFalse(state.isAuthenticated)
        assertTrue(state.isUnauthenticated)
    }

    @Test
    fun errorDoesNotRemovePreviousSession() {
        val session = UserSession(
            userId = "user-123",
            tenantId = "tenant-456",
            accountType = AccountType.CORPORATE
        )

        val state = AuthenticationUiState(
            session = session,
            isLoading = false,
            error = "Tenant access denied."
        )

        assertTrue(state.isAuthenticated)
        assertEquals(session, state.session)
        assertEquals("Tenant access denied.", state.error)
    }
}

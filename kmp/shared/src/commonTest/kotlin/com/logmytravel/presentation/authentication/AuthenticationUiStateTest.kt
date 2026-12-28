package com.logmytravel.presentation.authentication

import com.logmytravel.core.identity.AccountType
import com.logmytravel.core.identity.UserSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AuthenticationUiStateTest {

    private fun createSession() = UserSession(
        userId = "user-123",
        tenantId = "tenant-456",
        accountType = AccountType.INDIVIDUAL
    )

    @Test
    fun initialStateIsLoading() {
        val state = AuthenticationUiState()

        assertTrue(state.isLoading)
        assertFalse(state.isAuthenticated)
        assertFalse(state.isUnauthenticated)
        assertFalse(state.isAuthenticatedOffline)
        assertFalse(state.isAuthenticatedOnline)
        assertFalse(state.isOffline)
        assertEquals(null, state.session)
        assertEquals(null, state.error)
    }

    @Test
    fun authenticatedOnlineStateIsIdentifiedCorrectly() {
        val session = createSession()

        val state = AuthenticationUiState(
            session = session,
            isLoading = false
        )

        assertTrue(state.isAuthenticated)
        assertTrue(state.isAuthenticatedOnline)
        assertFalse(state.isAuthenticatedOffline)
        assertFalse(state.isUnauthenticated)
        assertEquals(session, state.session)
    }

    @Test
    fun authenticatedOfflineStateIsIdentifiedCorrectly() {
        val session = createSession()

        val state = AuthenticationUiState(
            session = session,
            isLoading = false,
            isOffline = true
        )

        assertTrue(state.isAuthenticated)
        assertTrue(state.isAuthenticatedOffline)
        assertFalse(state.isAuthenticatedOnline)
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
        assertFalse(state.isAuthenticatedOffline)
        assertFalse(state.isAuthenticatedOnline)
    }

    @Test
    fun errorDoesNotRemovePreviousSession() {
        val session = createSession()

        val state = AuthenticationUiState(
            session = session,
            isLoading = false,
            error = "Tenant access denied."
        )

        assertTrue(state.isAuthenticated)
        assertTrue(state.isAuthenticatedOnline)
        assertEquals(session, state.session)
        assertEquals("Tenant access denied.", state.error)
    }
}
